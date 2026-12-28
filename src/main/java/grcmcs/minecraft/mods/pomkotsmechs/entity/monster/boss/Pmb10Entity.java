package grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss;

import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.GenericPomkotsMonster;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Camouflaged trooper MK-1: shoulder rifle, charged shot, three-cell missile rack, boxing and kicks. */
public class Pmb10Entity extends HumanoidBossEntity {
    public Pmb10Entity(EntityType<? extends GenericPomkotsMonster> entityType, Level world) {
        super(entityType, world);
    }

    @Override
    public String getMechName() {
        return "pmb10";
    }

    @Override
    protected String dashFollowUp() {
        return "kick";
    }

    @Override
    protected void registerAttacks() {
        attack("rifle", 40, 38, AI_MODE_ALL, 10, -1, 25, true, this::rifle);
        attack("missile", 80, 38, AI_MODE_ALL, 15, -1, 20, false, this::missiles);
        attack("charge_shot", 120, 46, FROM_PHASE_2, 15, -1, 20, true, this::chargeShot);
        attack("punch", 40, 28, AI_MODE_ALL, 0, 18, 25, false, this::punch);
        attack("kick", 40, 28, AI_MODE_ALL, 0, 18, 25, false, this::kick);
        chargeAttack(FROM_PHASE_3, 20);
        grabAttack(AI_MODE_ALL, 25);
        replacedBy("rifle", BossArmament.RIGHT_SHOULDER);
        replacedBy("charge_shot", BossArmament.RIGHT_SHOULDER);
        replacedBy("missile", BossArmament.LEFT_SHOULDER);
        replacedBy("punch", BossArmament.RIGHT_HAND, BossArmament.LEFT_HAND);
        replacedBy("grab", BossArmament.RIGHT_HAND, BossArmament.LEFT_HAND);
    }

    @Override
    protected double[] preferredRange() {
        return new double[]{0, 22};
    }

    private void rifle(int tick, LivingEntity target) {
        if (tick >= 13 && tick <= 25 && (tick - 13) % 3 == 0) {
            grenade(target, new Vec3(-2.8, 12, 5), getMechData().bulletDamage, 1, 0.5F);
        }
    }

    private void chargeShot(int tick, LivingEntity target) {
        if (tick == 25) {
            Vec3 muzzle = new Vec3(-2.6, 11.5, 4);
            laserPulse(target, muzzle, 1.6F, getMechData().grenadeDamage * 1.5F, 5);
            muzzleFlash(muzzle, 70D);
        }
    }

    private void missiles(int tick, LivingEntity target) {
        int cell = tick == 13 ? 0 : tick == 17 ? 1 : tick == 21 ? 2 : -1;
        if (cell >= 0) {
            for (int i = 0; i < 4; i++) {
                missile(target, new Vec3(2.3 + cell * 1.35 + (i % 2 - 0.5) * 0.5, 12 + i / 2 * 0.7, 3.2),
                        -20F - i * 6, (i % 2 == 0 ? 1 : -1) * (12F + cell * 8), 4F);
            }
        }
    }

    private void punch(int tick, LivingEntity target) {
        if (tick < 16) {
            closeIn(target, 7);
        }
        if (tick == 9 || tick == 17) {
            strike(8, 11, 0.6F, 5, 1);
        }
    }

    private void kick(int tick, LivingEntity target) {
        if (tick < 10) {
            closeIn(target, 7);
        } else if (tick == 10) {
            strike(8, 12, 1F, 12, 3);
        }
    }
}
