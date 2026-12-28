package grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss;

import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.GenericPomkotsMonster;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.custom.ReusableLaserEmitter;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** What both forms of the main villain share: claws, kick, chest beam and the roar on entering a new phase. */
public abstract class Pmb12BaseEntity extends HumanoidBossEntity {
    private int lastPhase = 0;

    protected Pmb12BaseEntity(EntityType<? extends GenericPomkotsMonster> entityType, Level world) {
        super(entityType, world);
    }

    @Override
    protected void registerAttacks() {
        attack("claw", 30, 28, AI_MODE_ALL, 0, 20, 30, false, this::claw);
        attack("kick", 40, 28, AI_MODE_ALL, 0, 18, 20, false, this::kick);
        scriptedAction("roar", 46, this::roar);
        grabAttack(AI_MODE_ALL, 30);
        replacedBy("claw", BossArmament.RIGHT_HAND, BossArmament.LEFT_HAND);
        replacedBy("grab", BossArmament.RIGHT_HAND, BossArmament.LEFT_HAND);
    }

    @Override
    protected double armHeight() {
        return 11.3;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.isServerSide() || !this.isAlive() || this.getAiMode() <= 0) {
            return;
        }
        int phase = this.getAiMode();
        if (lastPhase > 0 && phase > lastPhase && !this.isStunning()) {
            this.actionController.reset();
            this.actionController.getAction("roar").startAction();
        }
        lastPhase = phase;
    }

    private void claw(int tick, LivingEntity target) {
        if (tick < 16) {
            closeIn(target, 7);
        }
        if (tick == 10 || tick == 17) {
            strike(8, 13, 0.7F, 5, 1);
        }
    }

    private void kick(int tick, LivingEntity target) {
        if (tick < 10) {
            closeIn(target, 7);
        } else if (tick == 10) {
            strike(8, 12, 1F, 12, 3);
        }
    }

    /** Sustained beam from the chest, aimed when it fires so that it can be dodged sideways. */
    protected void beam(int tick, LivingEntity target) {
        if (tick == 23) {
            ReusableLaserEmitter.sustained((ServerLevel) this.level(), this, local(0, 8.6, 3.4),
                    target.position().add(0, target.getBbHeight() * 0.3, 0), 1.6F, 140F,
                    getMechData().grenadeDamage * 0.4F, 24, 4, 3);
        }
    }

    private void roar(int tick, LivingEntity target) {
        if (tick == 16) {
            strike(0, 26, 0.3F, 14, 2);
        }
    }
}
