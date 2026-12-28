package grcmcs.minecraft.mods.pomkotsmechs.misc;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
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
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * PORT-NOTE(26.3): Explosion is an interface now and ServerExplosion keeps block handling private
 * (it always drops items through onExplosionHit). The explosion is therefore run with KEEP, so super only
 * does the game event and entity damage/knockback, and the exploded blocks are then removed here without
 * drops and without fire, like the 1.20.1 finalizeExplosion override. Client-side sound/particles are
 * handled by Utils.explode. Because super runs with KEEP, getBlockInteraction() reports KEEP.
 */
public class ExplosionNoDrop extends ServerExplosion {

    private static final int MAX_SKIP_REACH = 128;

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

    /** The return value has no meaning here, see {@link #skipUnusedBlockRays()}. */
    @Override
    public int explode() {
        int n = super.explode();

        if (this.destroyBlocks) {
            ServerLevel level = this.level();
            List<BlockPos> toBlow = ExplosionBlockRays.collect(this, this.calc, level, level::isInWorldBounds, level.getRandom());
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

    /**
     * super.explode() also calculates the exploded blocks, but with KEEP and no fire it only uses their number.
     * This leaves the random source as that calculation would. False if it could load a chunk and so has to run.
     */
    public boolean skipUnusedBlockRays() {
        ServerLevel level = this.level();
        Vec3 center = this.center();
        int reach = ExplosionBlockRays.maxReach(this.radius());
        // The coordinate test is false for NaN too, and keeps the chunk loop below from overflowing
        if (!(Math.abs(center.x) < 1.0E8D) || !(Math.abs(center.z) < 1.0E8D) || reach > MAX_SKIP_REACH) {
            return false;
        }

        // Not hasChunk(): that is already true for a chunk that a block lookup would still have to finish loading
        int maxChunkX = SectionPos.blockToSectionCoord(Mth.floor(center.x) + reach);
        int maxChunkZ = SectionPos.blockToSectionCoord(Mth.floor(center.z) + reach);
        for (int chunkX = SectionPos.blockToSectionCoord(Mth.floor(center.x) - reach); chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = SectionPos.blockToSectionCoord(Mth.floor(center.z) - reach); chunkZ <= maxChunkZ; chunkZ++) {
                if (level.getChunkSource().getChunkNow(chunkX, chunkZ) == null) {
                    return false;
                }
            }
        }

        for (int i = 0; i < ExplosionBlockRays.RAY_COUNT; i++) {
            level.getRandom().nextFloat();
        }
        return true;
    }
}
