package grcmcs.minecraft.mods.pomkotsmechs.misc;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Util;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.EntityBasedExplosionDamageCalculator;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * PORT-NOTE(26.3): Explosion is an interface now and ServerExplosion keeps block handling private
 * (it always drops items through onExplosionHit). The explosion is therefore run with KEEP, so super only
 * does the game event and entity damage/knockback, and the exploded blocks are then removed here without
 * drops and without fire, like the 1.20.1 finalizeExplosion override. Client-side sound/particles are
 * handled by Utils.explode. Because super runs with KEEP, getBlockInteraction() reports KEEP.
 */
public class ExplosionNoDrop extends ServerExplosion {

    private final ExplosionDamageCalculator calc;
    private final boolean destroyBlocks;

    public ExplosionNoDrop(ServerLevel level, @Nullable Entity entity, double x, double y, double z, float scale, boolean fire, Explosion.BlockInteraction blockInteraction) {
        this(level, entity, new Vec3(x, y, z), scale, blockInteraction,
                entity == null ? new ExplosionDamageCalculator() : new EntityBasedExplosionDamageCalculator(entity));
    }

    private ExplosionNoDrop(ServerLevel level, @Nullable Entity entity, Vec3 center, float scale, Explosion.BlockInteraction blockInteraction, ExplosionDamageCalculator calc) {
        // fire is ignored, as in 1.20.1 (the finalizeExplosion override never created fire)
        super(level, entity, null, calc, center, scale, false, Explosion.BlockInteraction.KEEP);
        this.calc = calc;
        this.destroyBlocks = blockInteraction != Explosion.BlockInteraction.KEEP;
    }

    // FIX(26.3): with mobGriefing off, ServerExplosion only hits item frames, paintings, armor stands and item entities
    // when the block interaction allows it, and ours always runs as KEEP. 1.20.1 explosions hit them regardless.
    @Override
    public boolean shouldAffectBlocklikeEntities() {
        return true;
    }

    @Override
    public int explode() {
        int n = super.explode();

        if (this.destroyBlocks) {
            ServerLevel level = this.level();
            List<BlockPos> toBlow = this.calculatePositions();
            Util.shuffle(toBlow, level.getRandom());

            for (BlockPos blockPos : toBlow) {
                BlockState blockState = level.getBlockState(blockPos);
                net.minecraft.world.level.block.Block block = blockState.getBlock();
                if (!blockState.isAir()) {
                    ProfilerFiller profiler = Profiler.get();
                    profiler.push("explosion_blocks");
                    level.setBlock(blockPos, Blocks.AIR.defaultBlockState(), 3);
                    block.wasExploded(level, blockPos, this);
                    profiler.pop();
                }
            }
        }

        return n;
    }

    /** Copy of the private ServerExplosion.calculateExplodedPositions(). */
    private List<BlockPos> calculatePositions() {
        ServerLevel level = this.level();
        Vec3 center = this.center();
        float radius = this.radius();
        Set<BlockPos> toBlowSet = new HashSet<>();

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
                        float remainingPower = radius * (0.7F + level.getRandom().nextFloat() * 0.6F);
                        double xp = center.x;
                        double yp = center.y;
                        double zp = center.z;

                        while (remainingPower > 0.0F) {
                            BlockPos pos = BlockPos.containing(xp, yp, zp);
                            BlockState block = level.getBlockState(pos);
                            FluidState fluid = level.getFluidState(pos);
                            if (!level.isInWorldBounds(pos)) {
                                break;
                            }

                            Optional<Float> resistance = this.calc.getBlockExplosionResistance(this, level, pos, block, fluid);
                            if (resistance.isPresent()) {
                                remainingPower -= (resistance.get() + 0.3F) * 0.3F;
                            }

                            if (remainingPower > 0.0F && this.calc.shouldBlockExplode(this, level, pos, block, remainingPower)) {
                                toBlowSet.add(pos);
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
