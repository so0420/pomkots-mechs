package grcmcs.minecraft.mods.pomkotsmechs.util;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.IntSupplier;

/**
 * FIX(26.3): in 1.20.1 our entities emptied checkInsideBlocks(), which only skipped Block#entityInside. stepOn
 * (Entity.move), lava (Entity.baseTick -> lavaHurt) and the water/rain/bubble fire handling (Entity.move and the water
 * check in baseTick) lived outside it. In 26.3 they are part of the block-effects pass that isAffectedByBlocks()=false
 * disables, so the entities that return false re-apply them from applyEffectsFromBlocks() (same call site).
 */
public final class LegacyBlockEffects {
    private LegacyBlockEffects() {
    }

    /**
     * @param moveEffects false for entities whose 1.20.1 move() was a no-op: only the baseTick part (lava, water) ran
     * @param extinguishSound the entity's protected playEntityOnFireExtinguishedSound
     * @param fireImmuneTicks the entity's protected getFireImmuneTicks
     */
    public static void apply(LivingEntity entity, boolean moveEffects, Runnable extinguishSound, IntSupplier fireImmuneTicks) {
        if (entity.isRemoved() || entity.noPhysics) {
            return;
        }

        Level level = entity.level();
        if (moveEffects && entity.onGround()) {
            BlockPos effectPos = entity.getOnPosLegacy();
            BlockState effectState = level.getBlockState(effectPos);
            effectState.getBlock().stepOn(level, effectPos, effectState, entity);
        }

        boolean wasOnFire = entity.isOnFire();
        if (entity.isInLava()) {
            // 1.20.1 lavaHurt(): setSecondsOnFire(15) + hurt(lava, 4)
            entity.lavaIgnite();
            entity.lavaHurt();
        }

        if (!moveEffects) {
            // 1.20.1 baseTick: touching water clears the fire (updateInWaterStateAndDoFluidPushing)
            if (entity.isInWater()) {
                entity.clearFire();
            }
            return;
        }

        boolean inWaterRainOrBubble = entity.isInWaterOrRain() || entity.getInBlockState().is(Blocks.BUBBLE_COLUMN);
        int fireTicks = entity.getRemainingFireTicks();
        boolean resetFire = fireTicks <= 0 && fireTicks != -fireImmuneTicks.getAsInt();
        boolean extinguished = wasOnFire && inWaterRainOrBubble;
        // Reading every block of the box is the expensive part and normally (not burning) has nothing to change
        if ((resetFire || extinguished) && level.getBlockStatesIfLoaded(entity.getBoundingBox().deflate(1.0E-6))
                .noneMatch(state -> state.is(BlockTags.FIRE) || state.is(Blocks.LAVA))) {
            if (resetFire) {
                entity.setRemainingFireTicks(-fireImmuneTicks.getAsInt());
            }
            if (extinguished) {
                extinguishSound.run();
            }
        }

        if (entity.isOnFire() && inWaterRainOrBubble) {
            entity.setRemainingFireTicks(-fireImmuneTicks.getAsInt());
        }
    }
}
