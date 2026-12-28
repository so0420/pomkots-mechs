package grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss;

import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.GenericPomkotsMonster;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The main villain after its transformation, phases 3 and 4: six tentacles that stab, slam, sweep and fire. */
public class Pmb12mk2Entity extends Pmb12BaseEntity {
    /** Tentacle tips while firing; mirrored for the right side. */
    private static final Vec3[] TENTACLE_MUZZLES = {new Vec3(1.8, 11.9, 5.1), new Vec3(2.9, 9.2, 4.5), new Vec3(2.8, 6.4, 3.6)};

    public Pmb12mk2Entity(EntityType<? extends GenericPomkotsMonster> entityType, Level world) {
        super(entityType, world);
    }

    @Override
    public String getMechName() {
        return "pmb12mk2";
    }

    @Override
    protected int battlePhase(float healthRatio) {
        return healthRatio > 0.5F ? AI_MODE_BATTLE_PHASE_3 : AI_MODE_BATTLE_PHASE_4;
    }

    @Override
    protected String dashFollowUp() {
        return "stab";
    }

    @Override
    protected void registerAttacks() {
        super.registerAttacks();
        int[] phase4 = {AI_MODE_BATTLE_PHASE_4};
        attack("stab", 50, 48, AI_MODE_ALL, 0, 28, 35, true, this::stab);
        attack("tslam", 50, 36, AI_MODE_ALL, 0, 28, 25, false, this::slam);
        attack("tlaser", 100, 54, AI_MODE_ALL, 12, -1, 30, true, this::lasers);
        attack("spin", 80, 44, phase4, 0, 26, 30, false, this::spin);
        attack("beam", 120, 60, phase4, 12, -1, 25, false, this::beam);
        chargeAttack(AI_MODE_ALL, 20);
        scriptedAction("transform", 80, this::transforming);
    }

    /** Plays the entrance in which the tentacles burst out. */
    public void transform() {
        this.actionController.getAction("transform").startAction();
    }

    private void transforming(int tick, LivingEntity target) {
        if (tick == 49) {
            strike(0, 26, 0.3F, 14, 2);
        }
    }

    private void stab(int tick, LivingEntity target) {
        if (tick < 28) {
            closeIn(target, 10);
        }
        if (tick >= 11 && tick <= 31 && (tick - 11) % 4 == 0) {
            strike(9, 13, 0.4F, 2, 0.4);
        }
    }

    private void slam(int tick, LivingEntity target) {
        if (tick < 15) {
            closeIn(target, 9);
        } else if (tick == 17) {
            strike(9, 18, 1.2F, 8, 2.5);
        }
    }

    private void lasers(int tick, LivingEntity target) {
        if (tick >= 21 && tick <= 41 && (tick - 21) % 4 == 0) {
            int shot = (tick - 21) / 4;
            Vec3 tip = TENTACLE_MUZZLES[shot / 2];
            laserPulse(target, shot % 2 == 0 ? tip : tip.multiply(-1, 1, 1), 0.8F, getMechData().bulletDamage * 1.5F, 3);
        }
    }

    private void spin(int tick, LivingEntity target) {
        if (tick == 13 || tick == 19 || tick == 25) {
            strike(0, 22, 0.6F, 9, 1.5);
        }
    }
}
