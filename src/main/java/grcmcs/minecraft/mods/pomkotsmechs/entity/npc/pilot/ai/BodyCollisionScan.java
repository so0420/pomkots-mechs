package grcmcs.minecraft.mods.pomkotsmechs.entity.npc.pilot.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

/**
 * Answers {@code level.noCollision(entity, box)} for many overlapping boxes from a single read of the area around them.
 * Follows {@link net.minecraft.world.level.BlockCollisions} cell by cell, so every answer is the one vanilla gives.
 * Only valid until the world or the entity changes.
 */
final class BodyCollisionScan {
    private static final double CURSOR_MARGIN = 1.0E-7D; // BlockCollisions

    private final Entity entity;
    private final Level level;
    private final CollisionContext context;
    private final AABB area;
    private final List<Cell> cells = new ArrayList<>();
    private final boolean complete;
    private boolean surroundingsChecked;
    private boolean noEntities;
    private boolean noBorder;

    /** @param area contains every box that will be asked for */
    BodyCollisionScan(Entity entity, AABB area) {
        this.entity = entity;
        this.level = entity.level();
        this.context = CollisionContext.of(entity);
        this.area = area;
        this.complete = !level.isDebug() && readCells();
    }

    /** Same result as {@code entity.level().noCollision(entity, box)}. */
    static boolean noCollision(Entity entity, AABB box) {
        return new BodyCollisionScan(entity, box).noCollision(box);
    }

    boolean noCollision(AABB box) {
        if (!complete) return level.noCollision(entity, box);
        if (!noBlockCollision(box)) return false;
        if (!surroundingsChecked) {
            // The margin covers the tolerances of the entity and shape tests: nothing here means nothing in any box.
            AABB wide = area.inflate(1.0E-6D);
            noEntities = level.noEntityCollision(entity, wide);
            noBorder = level.noBorderCollision(entity, wide);
            surroundingsChecked = true;
        }
        return (noEntities || level.noEntityCollision(entity, box))
                && (noBorder || level.noBorderCollision(entity, box));
    }

    /** @return false when a chunk is not there; vanilla has to decide then, as it may wait for one that is loading */
    private boolean readCells() {
        int x0 = lower(area.minX), x1 = upper(area.maxX);
        int y0 = lower(area.minY), y1 = upper(area.maxY);
        int z0 = lower(area.minZ), z1 = upper(area.maxZ);
        for (int chunkZ = z0 >> 4; chunkZ <= z1 >> 4; chunkZ++) {
            for (int chunkX = x0 >> 4; chunkX <= x1 >> 4; chunkX++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
                if (chunk == null) return false;
                LevelChunkSection[] sections = chunk.getSections();
                for (int sectionY = y0 >> 4; sectionY <= y1 >> 4; sectionY++) {
                    int index = chunk.getSectionIndexFromSectionY(sectionY);
                    if (index < 0 || index >= sections.length || sections[index].hasOnlyAir()) continue;
                    LevelChunkSection section = sections[index];
                    int baseX = SectionPos.sectionToBlockCoord(chunkX);
                    int baseY = SectionPos.sectionToBlockCoord(sectionY);
                    int baseZ = SectionPos.sectionToBlockCoord(chunkZ);
                    int maxX = Math.min(x1, baseX + 15);
                    int maxY = Math.min(y1, baseY + 15);
                    int maxZ = Math.min(z1, baseZ + 15);
                    for (int y = Math.max(y0, baseY); y <= maxY; y++) {
                        for (int z = Math.max(z0, baseZ); z <= maxZ; z++) {
                            for (int x = Math.max(x0, baseX); x <= maxX; x++) {
                                BlockState state = section.getBlockState(x & 15, y & 15, z & 15);
                                if (state.isAir()) continue;
                                // A cell on the rim of the area is on the rim of every box that reaches it.
                                int rim = rim(x, x0, x1) + rim(y, y0, y1) + rim(z, z0, z1);
                                if (rim == 0 || counts(state, rim) || counts(state, 2) && rim < 3) {
                                    cells.add(new Cell(x, y, z, state));
                                }
                            }
                        }
                    }
                }
            }
        }
        return true;
    }

    private boolean noBlockCollision(AABB box) {
        if (cells.isEmpty()) return true;
        int x0 = lower(box.minX), x1 = upper(box.maxX);
        int y0 = lower(box.minY), y1 = upper(box.maxY);
        int z0 = lower(box.minZ), z1 = upper(box.maxZ);
        VoxelShape boxShape = null;
        for (Cell cell : cells) {
            int x = cell.x, y = cell.y, z = cell.z;
            if (x < x0 || x > x1 || y < y0 || y > y1 || z < z0 || z > z1) continue;
            if (!counts(cell.state, rim(x, x0, x1) + rim(y, y0, y1) + rim(z, z0, z1))) continue;
            VoxelShape shape = cell.shape();
            if (cell.fullBlock) {
                if (box.intersects(x, y, z, x + 1.0D, y + 1.0D, z + 1.0D)) return false;
            } else if (!shape.isEmpty()) {
                if (boxShape == null) boxShape = Shapes.create(box);
                if (Shapes.joinIsNotEmpty(shape, boxShape, BooleanOp.AND)) return false;
            }
        }
        return true;
    }

    private static int lower(double min) {
        return Mth.floor(min - CURSOR_MARGIN) - 1;
    }

    private static int upper(double max) {
        return Mth.floor(max + CURSOR_MARGIN) + 1;
    }

    private static int rim(int value, int first, int last) {
        return value == first || value == last ? 1 : 0;
    }

    /** Whether vanilla looks at this block in a cell on {@code rim} outer sides of the cursor range. */
    private static boolean counts(BlockState state, int rim) {
        return switch (rim) {
            case 0 -> true;
            case 1 -> state.hasLargeCollisionShape();
            case 2 -> state.is(Blocks.MOVING_PISTON);
            default -> false;
        };
    }

    private final class Cell {
        private final int x;
        private final int y;
        private final int z;
        private final BlockState state;
        private VoxelShape shape;
        private boolean fullBlock;

        private Cell(int x, int y, int z, BlockState state) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.state = state;
        }

        private VoxelShape shape() {
            if (shape == null) {
                BlockPos pos = new BlockPos(x, y, z);
                VoxelShape local = context.getCollisionShape(state, level, pos);
                fullBlock = local == Shapes.block();
                shape = fullBlock ? local : local.move(pos);
            }
            return shape;
        }
    }
}
