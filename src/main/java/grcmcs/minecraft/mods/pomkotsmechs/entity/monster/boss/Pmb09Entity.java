package grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss;

import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.GenericPomkotsMonster;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Four-cannon artillery machine: salvoes, falling barrages, gun arms and a heavy overhead blow. */
public class Pmb09Entity extends HumanoidBossEntity {
    public Pmb09Entity(EntityType<? extends GenericPomkotsMonster> entityType, Level world) {
        super(entityType, world);
    }

    @Override
    public String getMechName() {
        return "pmb09";
    }

    @Override
    protected String dashFollowUp() {
        return "slam";
    }

    @Override
    protected void registerAttacks() {
        attack("cannon", 60, 44, AI_MODE_ALL, 15, -1, 25, true, this::cannon);
        attack("armgun", 40, 10, 5, AI_MODE_ALL, 0, -1, 20, true, this::armGun);
        attack("mortar", 160, 76, FROM_PHASE_2, 20, -1, 20, false, this::mortar);
        attack("slam", 40, 32, AI_MODE_ALL, 0, 22, 30, false, this::slam);
        attack("punch", 40, 28, AI_MODE_ALL, 0, 18, 15, false, this::punch);
        chargeAttack(FROM_PHASE_3, 15);
        replacedBy("cannon", BossArmament.RIGHT_SHOULDER, BossArmament.LEFT_SHOULDER);
        replacedBy("mortar", BossArmament.RIGHT_SHOULDER, BossArmament.LEFT_SHOULDER);
        replacedBy("armgun", BossArmament.RIGHT_HAND, BossArmament.LEFT_HAND);
    }

    @Override
    protected double[] preferredRange() {
        return new double[]{12, 34};
    }

    private void cannon(int tick, LivingEntity target) {
        // left inner, right inner, left outer, right outer
        int shot = tick >= 15 && tick <= 27 && (tick - 15) % 4 == 0 ? (tick - 15) / 4 : -1;
        if (shot >= 0) {
            grenade(target, new Vec3((shot < 2 ? 1.0 : 1.9) * (shot % 2 == 0 ? 1 : -1), 10.7, shot < 2 ? 5 : 4.4),
                    getMechData().grenadeDamage, 4, 0.5F);
        }
    }

    private void armGun(int tick, LivingEntity target) {
        if (tick == 2 || tick == 7) {
            grenade(target, new Vec3(tick == 2 ? 2.7 : -2.7, 9.3, 5.6), getMechData().bulletDamage, 1, 1.5F);
        }
    }

    private void mortar(int tick, LivingEntity target) {
        if (tick >= 17 && tick <= 29 && (tick - 17) % 4 == 0) {
            int shot = (tick - 17) / 4;
            muzzleFlash(new Vec3((shot < 2 ? 1.0 : 1.9) * (shot % 2 == 0 ? 1 : -1), 14.4, -1.5), 50D);
        } else if (tick >= 40 && tick <= 72 && tick % 4 == 0) {
            double spread = tick % 12 == 4 ? 2 : 14;       // every third shell goes for the target itself
            fallingShell(target.position().add((random.nextDouble() - 0.5) * 2 * spread, 0,
                    (random.nextDouble() - 0.5) * 2 * spread), getMechData().grenadeDamage);
        }
    }

    private void slam(int tick, LivingEntity target) {
        if (tick < 14) {
            closeIn(target, 8);
        } else if (tick == 16) {
            strike(9, 16, 1.3F, 8, 2);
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
}
