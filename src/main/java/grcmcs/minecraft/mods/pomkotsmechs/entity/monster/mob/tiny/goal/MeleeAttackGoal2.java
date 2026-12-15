package grcmcs.minecraft.mods.pomkotsmechs.entity.monster.mob.tiny.goal;

import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.mob.BaseSmallMonsterEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;


public class MeleeAttackGoal2 extends MeleeAttackGoal {
    public MeleeAttackGoal2(PathfinderMob pathfinderMob, double d, boolean bl) {
        super(pathfinderMob, d, bl);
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
