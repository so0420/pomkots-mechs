package grcmcs.minecraft.mods.pomkotsmechs.entity.monster.mob.tiny.goal;

import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.mob.BaseSmallMonsterEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;


public class MeleeAttackGoal2 extends MeleeAttackGoal {
    public MeleeAttackGoal2(PathfinderMob pathfinderMob, double d, boolean bl) {
        super(pathfinderMob, d, bl);
    }

    // Mirrors vanilla's private lastCanUseCheck (both are only updated here, so they stay in step).
    private long pomkots$lastCanUseCheck;

    // FIX(26.3): 1.20.1 MeleeAttackGoal.canUse fell back to the (overridden) getAttackReachSqr when no path could be
    // built; 26.3 uses mob.isWithinMeleeAttackRange instead. Restore the custom-reach fallback.
    @Override
    public boolean canUse() {
        long time = this.mob.level().getGameTime();
        if (time - this.pomkots$lastCanUseCheck < 20L) {
            return false;
        }
        this.pomkots$lastCanUseCheck = time;
        if (super.canUse()) {
            return true;
        }
        LivingEntity target = this.mob.getTarget();
        return target != null && target.isAlive()
                && this.getAttackReachSqr(target) >= this.mob.distanceToSqr(target.getX(), target.getY(), target.getZ());
    }

    // PORT-NOTE(26.3): checkAndPerformAttack lost its distance parameter and getAttackReachSqr was removed; the distance is
    // computed here the way 1.20.1 MeleeAttackGoal passed it. The non-small-mob branch uses the 26.3 vanilla reach check.
    @Override
    protected void checkAndPerformAttack(LivingEntity livingEntity) {
        if (this.mob instanceof BaseSmallMonsterEntity small) {
            double d = this.mob.distanceToSqr(livingEntity.getX(), livingEntity.getY(), livingEntity.getZ());
            if (d <= this.getAttackReachSqr(livingEntity)) {
                small.tryAttack();
            }
        } else {
            super.checkAndPerformAttack(livingEntity);
        }
    }

    protected double getAttackReachSqr(LivingEntity livingEntity) {
        return (double)(this.mob.getBbWidth() * 3.0F * this.mob.getBbWidth() * 3.0F + livingEntity.getBbWidth());
    }
}
