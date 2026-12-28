package grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.GenericPomkotsMonster;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.custom.BulletBeamEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.custom.BulletGrenadeEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.custom.BulletMachineEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Red ace that turns into an aircraft: rail rifle and binder missiles on foot, and in the air strafing and bombing
 * passes over the target until it drops back onto its feet.
 */
public class Pmb13Entity extends HumanoidBossEntity {
    private static final int TAKE_OFF = 13;
    private static final int CRUISE = 26;
    private static final int PULL_UP = 104;
    private static final int DROP = 114;
    private static final double AIR_SPEED = 1.35;
    private static final double ALTITUDE = 13;
    private static final float TURN_RATE = 9;

    private boolean flying;

    public Pmb13Entity(EntityType<? extends GenericPomkotsMonster> entityType, Level world) {
        super(entityType, world);
    }

    @Override
    public String getMechName() {
        return "pmb13";
    }

    @Override
    protected String dashFollowUp() {
        return "kick";
    }

    @Override
    protected void registerAttacks() {
        attack("rifle", 50, 38, AI_MODE_ALL, 10, -1, 30, true, this::rifle);
        attack("missile", 90, 39, AI_MODE_ALL, 12, -1, 20, false, this::missiles);
        attack("charge_shot", 140, 46, FROM_PHASE_2, 15, -1, 20, true, this::chargeShot);
        attack("jet", 260, 138, AI_MODE_ALL, 12, 90, 45, false, this::jetRun);
        attack("punch", 50, 28, AI_MODE_ALL, 0, 16, 20, false, this::punch);
        attack("kick", 50, 28, AI_MODE_ALL, 0, 18, 25, false, this::kick);
        chargeAttack(FROM_PHASE_3, 15);
        replacedBy("rifle", BossArmament.RIGHT_HAND);
        replacedBy("charge_shot", BossArmament.RIGHT_HAND);
        replacedBy("punch", BossArmament.RIGHT_HAND, BossArmament.LEFT_HAND);
    }

    @Override
    protected double[] preferredRange() {
        return new double[]{10, 34};
    }

    @Override
    public void tick() {
        super.tick();
        if (flying && this.getTarget() == null) {
            // nobody left to attack: break off and come down
            this.actionController.getAction("jet").stopAction();
            this.triggerAnim("action_controller", "onground");
        }
        // a lost target, a stagger, a stun or death can end the flight in mid-air
        if (flying && !this.actionController.getAction("jet").isInAction()) {
            flying = false;
            this.setNoGravity(false);
        }
    }

    private void rifle(int tick, LivingEntity target) {
        if (tick == 13 || tick == 17 || tick == 21 || tick == 25) {
            BossArmament.shoot(this, target, new BulletBeamEntity(PomkotsMechs.BULLET_BEAM.get(), this.level(), this,
                    getMechData().bulletDamage * 1.2F), new Vec3(-5.2, 9.7, 8), 5, 0.3F);
            BossArmament.sound(this, PomkotsMechs.SE_BEAM1.get(), 1.1F);
        }
    }

    private void chargeShot(int tick, LivingEntity target) {
        if (tick == 26) {
            Vec3 muzzle = new Vec3(-5.2, 8.1, 7.5);
            laserPulse(target, muzzle, 1.8F, getMechData().grenadeDamage * 1.5F, 5);
            muzzleFlash(muzzle, 70D);
        }
    }

    /** Ten missiles fan out of the binders at its hips. */
    private void missiles(int tick, LivingEntity target) {
        if (tick >= 13 && tick <= 25 && (tick - 13) % 3 == 0) {
            int volley = (tick - 13) / 3;
            for (int side = -1; side <= 1; side += 2) {
                missile(target, new Vec3(side * 3.5, 7.5, -2), -25F - volley * 9, -side * (25F + volley * 10), 5F);
            }
        }
    }

    /** Takes off, folds into the aircraft, attacks in passes and lands with a stomp. */
    private void jetRun(int tick, LivingEntity target) {
        if (tick < TAKE_OFF) {
            this.rotateToTarget(target);
        } else if (tick < CRUISE) {
            if (tick == TAKE_OFF) {
                flying = true;
                this.setNoGravity(true);
            }
            this.setDeltaMovement(forward().scale((tick - TAKE_OFF) * 0.08).add(0, 0.95, 0));
        } else if (tick < PULL_UP) {
            fly(target);
            airAttack(tick, target);
        } else if (tick < DROP) {
            this.setDeltaMovement(this.getDeltaMovement().multiply(0.75, 0.5, 0.75));
        } else if (flying) {
            this.setNoGravity(false);
            this.setDeltaMovement(this.getDeltaMovement().multiply(0.8, 0, 0.8).add(0, -2.2, 0));
            if (this.onGround()) {
                flying = false;
                this.setDeltaMovement(Vec3.ZERO);
                strike(0, 13, 0.6F, 5, 1);
            }
        }
    }

    private Vec3 forward() {
        return Vec3.directionFromRotation(0, this.getYRot());
    }

    /** Heads for the target, flies on past it for a while and comes around for the next pass. */
    private void fly(LivingEntity target) {
        Vec3 toTarget = target.position().subtract(this.position());
        double distance = toTarget.horizontalDistance();
        boolean leaving = toTarget.dot(forward()) < 0 && distance < 26;
        if (!leaving && distance > 6) {
            float wanted = (float) Math.toDegrees(Mth.atan2(toTarget.z, toTarget.x)) - 90;
            this.rotateDegree(this.getYRot() + Mth.clamp(Mth.wrapDegrees(wanted - this.getYRot()), -TURN_RATE, TURN_RATE));
        }
        double climb = Mth.clamp((toTarget.y + ALTITUDE) * 0.12, -0.5, 0.7);
        this.setDeltaMovement(forward().scale(AIR_SPEED).add(0, climb, 0));
        ((ServerLevel) this.level()).sendParticles(ParticleTypes.CLOUD, this.getX() - forward().x * 5, this.getY() + 9,
                this.getZ() - forward().z * 5, 4, 0.8, 0.3, 0.8, 0.02);
    }

    private void airAttack(int tick, LivingEntity target) {
        Vec3 toTarget = target.position().subtract(this.position()).multiply(1, 0, 1);
        double distance = toTarget.length();
        boolean ahead = distance > 10 && toTarget.normalize().dot(forward()) > 0.8;
        if (ahead && distance < 60 && tick % 2 == 0) {
            BossArmament.shoot(this, target, new BulletMachineEntity(PomkotsMechs.BULLET_MACHINE_LARGE.get(), this.level(), this,
                    getMechData().bulletDamage * 0.35F), new Vec3(tick % 4 == 0 ? 1.2 : -1.2, 9, 7), 5, 2.5F);
            if (tick % 4 == 0) {
                BossArmament.sound(this, PomkotsMechs.SE_GATLING_EVENT.get(), 0.9F);
            }
        }
        if (distance < 14 && tick % 3 == 0) {
            BulletGrenadeEntity bomb = new BulletGrenadeEntity(PomkotsMechs.BULLET_GRENADE.get(), this.level(), this,
                    getMechData().grenadeDamage * 0.7F);
            bomb.setNoGravity(true);
            bomb.setExplosionScale(4);
            bomb.setPos(local(tick % 2 == 0 ? 2 : -2, 6, 0));
            Vec3 drift = forward().scale(0.5);
            bomb.setDeltaMovement(drift.x, -1.5, drift.z);
            this.level().addFreshEntity(bomb);
        }
        if (tick % 20 == 0) {
            for (int side = -1; side <= 1; side += 2) {
                missile(target, new Vec3(side * 5, 10, -1), 10F, -side * 40F, 6F);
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
