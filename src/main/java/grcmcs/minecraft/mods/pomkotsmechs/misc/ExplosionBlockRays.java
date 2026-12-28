package grcmcs.minecraft.mods.pomkotsmechs.misc;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Copy of the private ServerExplosion.calculateExplodedPositions() that looks up each block once.
 *
 * <p>All rays start in the same block and visit most blocks many times, so the resistance of a block is remembered in
 * a flat grid around the center. The result is the same list in the same order: the set still sees the same first
 * insertions, and adding a position again never changed it.</p>
 */
final class ExplosionBlockRays {
    /** 16^3 - 14^3 directions, each drawing exactly one random float. */
    static final int RAY_COUNT = 1352;
    /** Blocks further away are looked up every time (radius above about 17). */
    private static final int MAX_CACHE_REACH = 32;

    private static final byte KNOWN = 1;
    private static final byte OUT_OF_WORLD = 2;
    private static final byte HAS_RESISTANCE = 4;
    private static final byte ADDED = 8;

    private ExplosionBlockRays() {
    }

    /** Upper bound of the distance in blocks that a ray gets from the center, with some margin. */
    static int maxReach(float radius) {
        return Mth.ceil(radius * 1.3F / 0.225F * 0.3F) + 2;
    }

    static List<BlockPos> collect(Explosion explosion, ExplosionDamageCalculator calc, BlockGetter level, Predicate<BlockPos> isInWorldBounds, RandomSource random) {
        Vec3 center = explosion.center();
        float radius = explosion.radius();
        Set<BlockPos> toBlowSet = new HashSet<>();

        int reach = Mth.clamp(maxReach(radius), 0, MAX_CACHE_REACH);
        int size = reach * 2 + 1;
        int minX = Mth.floor(center.x) - reach;
        int minY = Mth.floor(center.y) - reach;
        int minZ = Mth.floor(center.z) - reach;
        byte[] flagCache = new byte[size * size * size];
        float[] costCache = new float[flagCache.length];

        for (int xx = 0; xx < 16; xx++) {
            for (int yy = 0; yy < 16; yy++) {
                for (int zz = 0; zz < 16; zz++) {
                    if (xx == 0 || xx == 15 || yy == 0 || yy == 15 || zz == 0 || zz == 15) {
                        double xd = xx / 15.0F * 2.0F - 1.0F;
                        double yd = yy / 15.0F * 2.0F - 1.0F;
                        double zd = zz / 15.0F * 2.0F - 1.0F;
                        double d = Math.sqrt(xd * xd + yd * yd + zd * zd);
                        xd /= d;
                        yd /= d;
                        zd /= d;
                        float remainingPower = radius * (0.7F + random.nextFloat() * 0.6F);
                        double xp = center.x;
                        double yp = center.y;
                        double zp = center.z;

                        while (remainingPower > 0.0F) {
                            int x = Mth.floor(xp);
                            int y = Mth.floor(yp);
                            int z = Mth.floor(zp);
                            int cx = x - minX;
                            int cy = y - minY;
                            int cz = z - minZ;
                            boolean cached = cx >= 0 && cx < size && cy >= 0 && cy < size && cz >= 0 && cz < size;
                            int cell = cached ? (cx * size + cy) * size + cz : -1;
                            byte flags = cached ? flagCache[cell] : 0;
                            float cost = cached ? costCache[cell] : 0.0F;
                            BlockPos pos = null;
                            BlockState block = null;

                            if (flags == 0) {
                                pos = new BlockPos(x, y, z);
                                block = level.getBlockState(pos);
                                FluidState fluid = level.getFluidState(pos);
                                flags = KNOWN;
                                if (!isInWorldBounds.test(pos)) {
                                    flags |= OUT_OF_WORLD;
                                } else {
                                    Optional<Float> resistance = calc.getBlockExplosionResistance(explosion, level, pos, block, fluid);
                                    if (resistance.isPresent()) {
                                        flags |= HAS_RESISTANCE;
                                        cost = (resistance.get() + 0.3F) * 0.3F;
                                    }
                                }
                                if (cached) {
                                    flagCache[cell] = flags;
                                    costCache[cell] = cost;
                                }
                            }

                            if ((flags & OUT_OF_WORLD) != 0) {
                                break;
                            }

                            if ((flags & HAS_RESISTANCE) != 0) {
                                remainingPower -= cost;
                            }

                            if (remainingPower > 0.0F && (flags & ADDED) == 0) {
                                if (pos == null) {
                                    pos = new BlockPos(x, y, z);
                                    block = level.getBlockState(pos);
                                }
                                if (calc.shouldBlockExplode(explosion, level, pos, block, remainingPower)) {
                                    toBlowSet.add(pos);
                                    if (cached) {
                                        flagCache[cell] = (byte) (flags | ADDED);
                                    }
                                }
                            }

                            xp += xd * 0.3F;
                            yp += yd * 0.3F;
                            zp += zd * 0.3F;
                            remainingPower -= 0.22500001F;
                        }
                    }
                }
            }
        }

        return new ArrayList<>(toBlowSet);
    }
}
