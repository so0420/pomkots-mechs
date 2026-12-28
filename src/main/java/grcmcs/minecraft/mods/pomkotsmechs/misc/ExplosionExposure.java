package grcmcs.minecraft.mods.pomkotsmechs.misc;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.ArrayVoxelShape;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.CubeVoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

/**
 * Fast, bit-identical replacement for ServerExplosion.getSeenPercent.
 *
 * <p>Vanilla runs one Level.clip per sample point of the target box: about a thousand for a mech and more than a
 * hundred thousand for the largest boss hit boxes, all through the same few thousand blocks. Here the collision
 * shapes of those blocks are copied once into a flat grid and the rays walk the grid. The walk repeats
 * BlockGetter.traverseBlocks, VoxelShape.clip and AABB.clip operation by operation on the same doubles, but only
 * answers hit or miss, which is all the result depends on, and starts where the ray gets to the first non-empty
 * layer.</p>
 *
 * <p>The grid lives for one call. It must not be shared between entities, because damaging one can change blocks.</p>
 */
public final class ExplosionExposure {
    /** Returned when the fast path does not apply; the caller must then use the vanilla method. */
    public static final float UNSUPPORTED = Float.NaN;

    static final int PARALLEL_MIN_RAYS = 8192;
    private static final int MAX_GRID_SIZE = 256;
    private static final int MAX_GRID_VOLUME = 1 << 20;
    private static final double MAX_BOX_SIZE = 128.0D;
    /** Below this many rays per grid cell the shapes are looked up on demand instead of all in advance. */
    private static final double MIN_RAYS_PER_CELL_FOR_SCAN = 0.125D;

    // Grid cell values; everything from FIRST_SHAPE on is an index into the shape list.
    private static final int EMPTY = 0;
    private static final int UNRESOLVED = 1;
    private static final int FIRST_SHAPE = 2;

    /** Sections of a fully loaded chunk, or null. Must never load a chunk. */
    interface SectionLookup {
        @Nullable
        LevelChunkSection[] get(int chunkX, int chunkZ);
    }

    private final BlockGetter level;
    private final CollisionContext context;
    private final Vec3 center;
    private final Samples xSamples;
    private final Samples ySamples;
    private final Samples zSamples;

    // The grid is exactly the box of all blocks that the rays can visit.
    private final int minX;
    private final int minY;
    private final int minZ;
    private final int sizeX;
    private final int sizeY;
    private final int sizeZ;
    private int[] cells;

    private final Map<VoxelShape, Integer> shapeIds = new IdentityHashMap<>();
    private final List<ShapeBoxes> shapes = new ArrayList<>();

    /** @return the vanilla getSeenPercent result, or {@link #UNSUPPORTED} (NaN) */
    public static float compute(Vec3 center, Entity entity) {
        // The debug world does not store its blocks in the chunk sections
        if (!(entity.level() instanceof ServerLevel level) || level.isDebug()) {
            return UNSUPPORTED;
        }
        return compute(center, entity.getBoundingBox(), level, (chunkX, chunkZ) -> {
            // Not hasChunk(): that is already true for a chunk that vanilla would still have to finish loading
            LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
            return chunk == null ? null : chunk.getSections();
        }, CollisionContext.of(entity), PARALLEL_MIN_RAYS);
    }

    static float compute(Vec3 center, AABB box, BlockGetter level, SectionLookup sections, CollisionContext context, int parallelMinRays) {
        if (!isSupported(box.minX, box.maxX, center.x) || !isSupported(box.minY, box.maxY, center.y) || !isSupported(box.minZ, box.maxZ, center.z)) {
            return UNSUPPORTED;
        }

        ExplosionExposure exposure = new ExplosionExposure(center, box, level, context);
        return exposure.run(sections, parallelMinRays);
    }

    private static boolean isSupported(double min, double max, double center) {
        // false for NaN and infinity as well; the coordinate limit keeps the int cell arithmetic far from overflowing
        return max - min >= 0.0D && max - min <= MAX_BOX_SIZE && Math.abs(min) < 1.0E8D && Math.abs(center) < 1.0E8D;
    }

    private ExplosionExposure(Vec3 center, AABB box, BlockGetter level, CollisionContext context) {
        this.level = level;
        this.context = context;
        this.center = center;
        this.xSamples = new Samples(box.minX, box.maxX, true, center.x);
        this.ySamples = new Samples(box.minY, box.maxY, false, center.y);
        this.zSamples = new Samples(box.minZ, box.maxZ, true, center.z);
        this.minX = this.xSamples.minCell;
        this.minY = this.ySamples.minCell;
        this.minZ = this.zSamples.minCell;
        this.sizeX = this.xSamples.maxCell - this.minX + 1;
        this.sizeY = this.ySamples.maxCell - this.minY + 1;
        this.sizeZ = this.zSamples.maxCell - this.minZ + 1;
    }

    private float run(SectionLookup sectionLookup, int parallelMinRays) {
        if (this.sizeX > MAX_GRID_SIZE || this.sizeY > MAX_GRID_SIZE || this.sizeZ > MAX_GRID_SIZE
                || this.sizeX * this.sizeY * this.sizeZ > MAX_GRID_VOLUME) {
            return UNSUPPORTED;
        }

        int minChunkX = SectionPos.blockToSectionCoord(this.minX);
        int minChunkZ = SectionPos.blockToSectionCoord(this.minZ);
        int maxChunkX = SectionPos.blockToSectionCoord(this.minX + this.sizeX - 1);
        int maxChunkZ = SectionPos.blockToSectionCoord(this.minZ + this.sizeZ - 1);
        int chunksZ = maxChunkZ - minChunkZ + 1;
        LevelChunkSection[][] chunks = new LevelChunkSection[(maxChunkX - minChunkX + 1) * chunksZ][];
        for (int i = 0; i < chunks.length; i++) {
            chunks[i] = sectionLookup.get(minChunkX + i / chunksZ, minChunkZ + i % chunksZ);
            if (chunks[i] == null) {
                return UNSUPPORTED;
            }
        }

        this.cells = new int[this.sizeX * this.sizeY * this.sizeZ];
        int rays = this.xSamples.count * this.ySamples.count * this.zSamples.count;
        boolean hasUnresolved = true;
        if (rays >= this.cells.length * MIN_RAYS_PER_CELL_FOR_SCAN) {
            hasUnresolved = false;
            for (int i = 0; i < chunks.length; i++) {
                hasUnresolved |= this.scanChunk(chunks[i], minChunkX + i / chunksZ, minChunkZ + i % chunksZ);
            }
            if (!hasUnresolved && this.shapes.isEmpty()) {
                return 1.0F;
            }
            this.findNonEmptyBounds();
        } else {
            // No layer is known to be empty: every ray is walked from its start, with all entry steps left at 0
            Arrays.fill(this.cells, UNRESOLVED);
        }

        int hits;
        // Workers may only read the finished grid, never the level
        if (rays >= parallelMinRays && !hasUnresolved && this.shapes.stream().allMatch(shape -> shape.boxes != null)) {
            hits = IntStream.range(0, this.xSamples.count).parallel().map(this::countUnblockedRays).sum();
        } else {
            hits = 0;
            for (int i = 0; i < this.xSamples.count; i++) {
                hits += this.countUnblockedRays(i);
            }
        }
        return (float) hits / rays;
    }

    /** @return whether a cell had to be left UNRESOLVED */
    private boolean scanChunk(LevelChunkSection[] sections, int chunkX, int chunkZ) {
        int x0 = Math.max(this.minX, SectionPos.sectionToBlockCoord(chunkX));
        int x1 = Math.min(this.minX + this.sizeX - 1, SectionPos.sectionToBlockCoord(chunkX, 15));
        int z0 = Math.max(this.minZ, SectionPos.sectionToBlockCoord(chunkZ));
        int z1 = Math.min(this.minZ + this.sizeZ - 1, SectionPos.sectionToBlockCoord(chunkZ, 15));
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean hasUnresolved = false;

        for (int i = 0; i < sections.length; i++) {
            int sectionMinY = SectionPos.sectionToBlockCoord(this.level.getSectionYFromSectionIndex(i));
            int y0 = Math.max(this.minY, sectionMinY);
            int y1 = Math.min(this.minY + this.sizeY - 1, sectionMinY + 15);
            if (y0 > y1 || sections[i].hasOnlyAir()) {
                continue;
            }

            for (int y = y0; y <= y1; y++) {
                for (int x = x0; x <= x1; x++) {
                    for (int z = z0; z <= z1; z++) {
                        BlockState state = sections[i].getBlockState(x & 15, y & 15, z & 15);
                        if (state.is(Blocks.AIR)) {
                            continue;
                        }
                        int value;
                        if (state.getBlock().hasDynamicShape()) {
                            // May look up a block entity: only ask for the shape once a ray really gets there
                            value = UNRESOLVED;
                            hasUnresolved = true;
                        } else {
                            value = this.shapeId(state.getCollisionShape(this.level, pos.set(x, y, z), this.context));
                        }
                        this.cells[this.cellIndex(x, y, z)] = value;
                    }
                }
            }
        }
        return hasUnresolved;
    }

    private void findNonEmptyBounds() {
        int x0 = this.sizeX;
        int x1 = -1;
        int y0 = this.sizeY;
        int y1 = -1;
        int z0 = this.sizeZ;
        int z1 = -1;
        int cell = 0;
        for (int x = 0; x < this.sizeX; x++) {
            for (int y = 0; y < this.sizeY; y++) {
                for (int z = 0; z < this.sizeZ; z++) {
                    if (this.cells[cell++] != EMPTY) {
                        x0 = Math.min(x0, x);
                        x1 = x;
                        y0 = Math.min(y0, y);
                        y1 = Math.max(y1, y);
                        z0 = Math.min(z0, z);
                        z1 = Math.max(z1, z);
                    }
                }
            }
        }
        this.xSamples.findEntrySteps(this.minX + x0, this.minX + x1);
        this.ySamples.findEntrySteps(this.minY + y0, this.minY + y1);
        this.zSamples.findEntrySteps(this.minZ + z0, this.minZ + z1);
    }

    private int cellIndex(int x, int y, int z) {
        return ((x - this.minX) * this.sizeY + y - this.minY) * this.sizeZ + z - this.minZ;
    }

    private int shapeId(VoxelShape shape) {
        if (shape.isEmpty()) {
            return EMPTY;
        }
        Integer known = this.shapeIds.get(shape);
        if (known != null) {
            return known;
        }
        int id = FIRST_SHAPE + this.shapes.size();
        this.shapes.add(new ShapeBoxes(shape));
        this.shapeIds.put(shape, id);
        return id;
    }

    /**
     * Same walk as BlockGetter.traverseBlocks, for all rays of one x sample.
     *
     * <p>That walk merges the border crossings of the three axes in the order of their times, z before y before x when
     * equal. So the position after any crossing follows from counting the crossings of the other axes before it, and
     * the part of the walk through the empty surroundings can be skipped.</p>
     */
    private int countUnblockedRays(int xi) {
        int[] cells = this.cells;
        Samples xs = this.xSamples;
        Samples ys = this.ySamples;
        Samples zs = this.zSamples;
        int entryX = xs.entrySteps[xi];
        if (entryX < 0) {
            return ys.count * zs.count;
        }
        int stepX = xs.sign[xi] * this.sizeY * this.sizeZ;
        double tDeltaX = xs.tDelta[xi];
        double lengthX = xs.diff[xi] * xs.diff[xi];
        int unblocked = 0;

        for (int yi = 0; yi < ys.count; yi++) {
            int entryY = ys.entrySteps[yi];
            if (entryY < 0) {
                unblocked += zs.count;
                continue;
            }
            int stepY = ys.sign[yi] * this.sizeZ;
            double tDeltaY = ys.tDelta[yi];
            double lengthXY = lengthX + ys.diff[yi] * ys.diff[yi];

            rays:
            for (int zi = 0; zi < zs.count; zi++) {
                int entryZ = zs.entrySteps[zi];
                // No shape blocks a ray this short (VoxelShape.clip). Includes from.equals(to).
                if (entryZ < 0 || lengthXY + zs.diff[zi] * zs.diff[zi] < 1.0E-7) {
                    unblocked++;
                    continue;
                }

                double entryTimeX = entryX == 0 ? -1.0 : xs.times[xi][entryX - 1];
                double entryTimeY = entryY == 0 ? -1.0 : ys.times[yi][entryY - 1];
                double entryTimeZ = entryZ == 0 ? -1.0 : zs.times[zi][entryZ - 1];
                int stepsX = entryX;
                int stepsY = entryY;
                int stepsZ = entryZ;
                if (entryTimeX >= entryTimeY && entryTimeX >= entryTimeZ) {
                    if (entryX > 0) {
                        stepsY = ys.countStepsUntil(yi, entryTimeX, true);
                        stepsZ = zs.countStepsUntil(zi, entryTimeX, true);
                    }
                } else if (entryTimeY >= entryTimeZ) {
                    stepsX = xs.countStepsUntil(xi, entryTimeY, false);
                    stepsZ = zs.countStepsUntil(zi, entryTimeY, true);
                } else {
                    stepsX = xs.countStepsUntil(xi, entryTimeZ, false);
                    stepsY = ys.countStepsUntil(yi, entryTimeZ, false);
                }

                int stepZ = zs.sign[zi];
                int cell = this.cellIndex(xs.startCell[xi], ys.startCell[yi], zs.startCell[zi])
                        + stepsX * stepX + stepsY * stepY + stepsZ * stepZ;
                if (cells[cell] != EMPTY && this.isBlocked(cell, xi, yi, zi)) {
                    continue;
                }

                double tDeltaZ = zs.tDelta[zi];
                double tX = xs.times[xi][stepsX];
                double tY = ys.times[yi][stepsY];
                double tZ = zs.times[zi][stepsZ];
                while (tX <= 1.0 || tY <= 1.0 || tZ <= 1.0) {
                    if (tX < tY) {
                        if (tX < tZ) {
                            cell += stepX;
                            tX += tDeltaX;
                        } else {
                            cell += stepZ;
                            tZ += tDeltaZ;
                        }
                    } else if (tY < tZ) {
                        cell += stepY;
                        tY += tDeltaY;
                    } else {
                        cell += stepZ;
                        tZ += tDeltaZ;
                    }

                    if (cells[cell] != EMPTY && this.isBlocked(cell, xi, yi, zi)) {
                        continue rays;
                    }
                }
                unblocked++;
            }
        }
        return unblocked;
    }

    private boolean isBlocked(int cell, int xi, int yi, int zi) {
        int value = this.cells[cell];
        int column = cell / this.sizeZ;
        int x = this.minX + column / this.sizeY;
        int y = this.minY + column % this.sizeY;
        int z = this.minZ + cell % this.sizeZ;

        if (value == UNRESOLVED) {
            BlockPos pos = new BlockPos(x, y, z);
            value = this.shapeId(this.level.getBlockState(pos).getCollisionShape(this.level, pos, this.context));
            this.cells[cell] = value;
            if (value == EMPTY) {
                return false;
            }
        }

        ShapeBoxes shape = this.shapes.get(value - FIRST_SHAPE);
        if (shape.boxes == null) {
            Vec3 from = new Vec3(this.xSamples.from[xi], this.ySamples.from[yi], this.zSamples.from[zi]);
            return shape.shape.clip(from, this.center, new BlockPos(x, y, z)) != null;
        }
        return shape.contains(this.xSamples.probe[xi] - x, this.ySamples.probe[yi] - y, this.zSamples.probe[zi] - z)
                || shape.isHitFromOutside(x, y, z,
                        this.xSamples.from[xi], this.ySamples.from[yi], this.zSamples.from[zi],
                        this.xSamples.diff[xi], this.ySamples.diff[yi], this.zSamples.diff[zi]);
    }

    /** Everything about the rays that depends on one axis only, for each sample coordinate of that axis. */
    private static final class Samples {
        final int count;
        final double[] from;
        final double[] diff;
        final double[] probe;
        final int[] startCell;
        final int[] sign;
        final double[] tDelta;
        /** The t value of traverseBlocks before each step to the next block; ends with the first one above 1. */
        final double[][] times;
        /** Number of steps until the ray is level with the non-empty blocks; -1 if it never is. */
        final int[] entrySteps;
        final int minCell;
        final int maxCell;

        Samples(double min, double max, boolean centered, double to) {
            double step = 1.0 / ((max - min) * 2.0 + 1.0);
            double offset = (1.0 - Math.floor(1.0 / step) * step) / 2.0;
            int n = 0;
            for (double d = 0.0; d <= 1.0; d += step) {
                n++;
            }
            this.count = n;
            this.from = new double[n];
            this.diff = new double[n];
            this.probe = new double[n];
            this.startCell = new int[n];
            this.sign = new int[n];
            this.tDelta = new double[n];
            this.times = new double[n][];
            this.entrySteps = new int[n];

            int low = Integer.MAX_VALUE;
            int high = Integer.MIN_VALUE;
            int i = 0;
            // Accumulated like in vanilla; i * step would give other doubles
            for (double d = 0.0; d <= 1.0; d += step, i++) {
                double from = Mth.lerp(d, min, max);
                if (centered) {
                    from += offset;
                }
                this.from[i] = from;
                // VoxelShape.clip
                this.diff[i] = to - from;
                this.probe[i] = from + this.diff[i] * 0.001;
                // BlockGetter.traverseBlocks
                double rayEnd = Mth.lerp(-1.0E-7, to, from);
                double rayStart = Mth.lerp(-1.0E-7, from, to);
                double delta = rayEnd - rayStart;
                int cell = Mth.floor(rayStart);
                this.startCell[i] = cell;
                this.sign[i] = Mth.sign(delta);
                this.tDelta[i] = this.sign[i] == 0 ? Double.MAX_VALUE : this.sign[i] / delta;
                double t = this.tDelta[i] * (this.sign[i] > 0 ? 1.0 - Mth.frac(rayStart) : Mth.frac(rayStart));
                double[] sampleTimes = new double[(int) Math.abs(delta) + 4];
                int steps = 0;
                while (t <= 1.0) {
                    if (steps == sampleTimes.length - 1) {
                        sampleTimes = Arrays.copyOf(sampleTimes, sampleTimes.length * 2);
                    }
                    sampleTimes[steps++] = t;
                    t += this.tDelta[i];
                }
                sampleTimes[steps] = t;
                this.times[i] = Arrays.copyOf(sampleTimes, steps + 1);

                int endCell = cell + this.sign[i] * steps;
                low = Math.min(low, Math.min(cell, endCell));
                high = Math.max(high, Math.max(cell, endCell));
            }
            this.minCell = low;
            this.maxCell = high;
        }

        void findEntrySteps(int first, int last) {
            for (int i = 0; i < this.count; i++) {
                int cell = this.startCell[i];
                int steps = 0;
                if (cell < first || cell > last) {
                    steps = this.sign[i] * ((cell < first ? first : last) - cell);
                    if (steps <= 0 || steps >= this.times[i].length) {
                        steps = -1;
                    }
                }
                this.entrySteps[i] = steps;
            }
        }

        /** @return number of steps with a time before (or, if inclusive, at) the given time, which is at most 1 */
        int countStepsUntil(int sample, double time, boolean inclusive) {
            double[] times = this.times[sample];
            // A good guess, corrected with the exact values
            int n = Mth.clamp((int) ((time - times[0]) / this.tDelta[sample]), 0, times.length - 1);
            while (n > 0 && !(times[n - 1] < time || inclusive && times[n - 1] == time)) {
                n--;
            }
            while (times[n] < time || inclusive && times[n] == time) {
                n++;
            }
            return n;
        }
    }

    /** The boxes of a collision shape, so that the clip test needs neither allocations nor the shape itself. */
    private static final class ShapeBoxes {
        final VoxelShape shape;
        /** minX, minY, minZ, maxX, maxY, maxZ of each box; null when the shape has to be asked itself. */
        final double @Nullable [] boxes;

        ShapeBoxes(VoxelShape shape) {
            this.shape = shape;
            if (!canUseBoxes(shape)) {
                this.boxes = null;
                return;
            }
            List<AABB> aabbs = shape.toAabbs();
            this.boxes = new double[aabbs.size() * 6];
            int i = 0;
            for (AABB box : aabbs) {
                this.boxes[i++] = box.minX;
                this.boxes[i++] = box.minY;
                this.boxes[i++] = box.minZ;
                this.boxes[i++] = box.maxX;
                this.boxes[i++] = box.maxY;
                this.boxes[i++] = box.maxZ;
            }
        }

        /** VoxelShape.findIndex must agree with comparing box coordinates; for cube shapes only powers of two are exact. */
        private static boolean canUseBoxes(VoxelShape shape) {
            if (shape == Shapes.block() || shape.getClass() == ArrayVoxelShape.class) {
                return true;
            }
            return shape.getClass() == CubeVoxelShape.class
                    && Mth.isPowerOfTwo(shape.getCoords(Direction.Axis.X).size() - 1)
                    && Mth.isPowerOfTwo(shape.getCoords(Direction.Axis.Y).size() - 1)
                    && Mth.isPowerOfTwo(shape.getCoords(Direction.Axis.Z).size() - 1);
        }

        /** The "starts inside" test of VoxelShape.clip. */
        boolean contains(double x, double y, double z) {
            double[] b = this.boxes;
            for (int i = 0; i < b.length; i += 6) {
                if (b[i] <= x && x < b[i + 3] && b[i + 1] <= y && y < b[i + 4] && b[i + 2] <= z && z < b[i + 5]) {
                    return true;
                }
            }
            return false;
        }

        /** AABB.clip(Iterable, ...) != null */
        boolean isHitFromOutside(int blockX, int blockY, int blockZ, double fromX, double fromY, double fromZ, double dx, double dy, double dz) {
            double[] b = this.boxes;
            for (int i = 0; i < b.length; i += 6) {
                double x0 = b[i] + blockX;
                double y0 = b[i + 1] + blockY;
                double z0 = b[i + 2] + blockZ;
                double x1 = b[i + 3] + blockX;
                double y1 = b[i + 4] + blockY;
                double z1 = b[i + 5] + blockZ;
                if ((dx > 1.0E-7 && hitsFace(dx, dy, dz, x0, y0, y1, z0, z1, fromX, fromY, fromZ))
                        || (dx < -1.0E-7 && hitsFace(dx, dy, dz, x1, y0, y1, z0, z1, fromX, fromY, fromZ))
                        || (dy > 1.0E-7 && hitsFace(dy, dz, dx, y0, z0, z1, x0, x1, fromY, fromZ, fromX))
                        || (dy < -1.0E-7 && hitsFace(dy, dz, dx, y1, z0, z1, x0, x1, fromY, fromZ, fromX))
                        || (dz > 1.0E-7 && hitsFace(dz, dx, dy, z0, x0, x1, y0, y1, fromZ, fromX, fromY))
                        || (dz < -1.0E-7 && hitsFace(dz, dx, dy, z1, x0, x1, y0, y1, fromZ, fromX, fromY))) {
                    return true;
                }
            }
            return false;
        }

        /** AABB.clipPoint */
        private static boolean hitsFace(double da, double db, double dc, double point, double minB, double maxB, double minC, double maxC, double fromA, double fromB, double fromC) {
            double s = (point - fromA) / da;
            double pb = fromB + s * db;
            double pc = fromC + s * dc;
            return 0.0 < s && s < 1.0 && minB - 1.0E-7 < pb && pb < maxB + 1.0E-7 && minC - 1.0E-7 < pc && pc < maxC + 1.0E-7;
        }
    }
}
