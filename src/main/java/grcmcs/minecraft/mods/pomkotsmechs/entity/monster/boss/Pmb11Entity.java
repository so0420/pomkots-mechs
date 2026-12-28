package grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss;

import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.GenericPomkotsMonster;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.MineEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.custom.BulletGrenadeEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Winged missile carrier that keeps its distance: bombing runs over the target, swarms from the wings, vertical
 * launches and a shoulder cannon. Whoever gets close faces a jump back that leaves mines behind.
 */
public class Pmb11Entity extends HumanoidBossEntity {
    private boolean bombing;
    private Vec3 bombingCourse = Vec3.ZERO;

    public Pmb11Entity(EntityType<? extends GenericPomkotsMonster> entityType, Level world) {
        super(entityType, world);
    }

    @Override
    public String getMechName() {
        return "pmb11";
    }

    @Override
    protected String dashFollowUp() {
        return "punch";
    }

    @Override
    protected void registerAttacks() {
        attack("swarm", 80, 42, AI_MODE_ALL, 15, -1, 25, false, this::swarm);
        attack("cannon", 80, 50, AI_MODE_ALL, 15, -1, 20, true, this::cannon);
        attack("vertical", 120, 40, FROM_PHASE_2, 10, -1, 20, false, this::vertical);
        attack("mines", 200, 34, FROM_PHASE_3, 0, 50, 10, false, this::mines);
        attack("skybomb", 240, 110, AI_MODE_ALL, 14, 70, 45, false, this::bombingRun);
        attack("backstep", 90, 34, AI_MODE_ALL, 0, 18, 50, false, this::backstep);
        attack("punch", 60, 28, AI_MODE_ALL, 0, 16, 15, false, this::punch);
        chargeAttack(FROM_PHASE_3, 10);
        replacedBy("cannon", BossArmament.LEFT_SHOULDER);
        replacedBy("vertical", BossArmament.RIGHT_SHOULDER);
        replacedBy("punch", BossArmament.RIGHT_HAND, BossArmament.LEFT_HAND);
    }

    @Override
    protected double[] preferredRange() {
        return new double[]{18, 40};
    }

    @Override
    public void tick() {
        super.tick();
        // a stagger, a stun or death can end the run in mid-air
        if (bombing && !this.actionController.getAction("skybomb").isInAction()) {
            bombing = false;
            this.setNoGravity(false);
        }
    }

    /** Takes off, crosses over the target in a straight line dropping bombs and comes down hard on the far side. */
    private void bombingRun(int tick, LivingEntity target) {
        if (tick == 10) {
            bombing = true;
            this.setNoGravity(true);
        } else if (tick > 10 && tick <= 24) {
            this.setDeltaMovement(0, 1.1, 0);
        } else if (tick > 24 && tick <= 76) {
            if (tick == 25) {
                Vec3 toTarget = target.position().subtract(this.position()).multiply(1, 0, 1);
                double distance = Math.max(toTarget.length(), 1);
                bombingCourse = toTarget.scale(Math.clamp((distance + 24) / 52, 0.5, 1.6) / distance);
                this.rotateToTarget(target);
            }
            this.setDeltaMovement(bombingCourse);
            if (tick % 4 == 0) {
                BulletGrenadeEntity bomb = new BulletGrenadeEntity(PomkotsMechs.BULLET_GRENADE.get(), this.level(), this,
                        getMechData().grenadeDamage * 0.7F);
                bomb.setNoGravity(true);
                bomb.setExplosionScale(4);
                bomb.setPos(local(tick % 8 == 0 ? 3 : -3, 1, 0));
                bomb.setDeltaMovement(bombingCourse.x * 0.5, -1.5, bombingCourse.z * 0.5);
                this.level().addFreshEntity(bomb);
            }
            if (tick % 13 == 0) {
                for (int side = -1; side <= 1; side += 2) {
                    missile(target, new Vec3(side * 5.5, 11.5, 0), 20F, -side * 60F, 6F);
                }
            }
        } else if (tick > 76 && bombing) {
            this.setNoGravity(false);
            this.setDeltaMovement(this.getDeltaMovement().multiply(0.8, 0, 0.8).add(0, -1.8, 0));
            if (this.onGround()) {
                bombing = false;
                this.setDeltaMovement(Vec3.ZERO);
                strike(0, 13, 0.6F, 5, 1);
            }
        }
    }

    /** Boosts away from an attacker, leaving mines where it stood, and answers with a quick volley. */
    private void backstep(int tick, LivingEntity target) {
        if (tick >= 5 && tick <= 14) {
            Vec3 away = this.position().subtract(target.position()).multiply(1, 0, 1).normalize().scale(1.7);
            this.setDeltaMovement(away.x, this.getDeltaMovement().y, away.z);
            this.rotateToTarget(target);
            if (tick % 3 == 0) {
                dropMine(new Vec3(3.3, 3, 1), new Vec3(-away.x * 0.1, 0.2, -away.z * 0.1));
                dropMine(new Vec3(-3.3, 3, 1), new Vec3(-away.x * 0.1, 0.2, -away.z * 0.1));
            }
        } else if (tick == 18 || tick == 22 || tick == 26) {
            for (int side = -1; side <= 1; side += 2) {
                missile(target, new Vec3(side * 5.5, 11.5, 1.4), -8F, -side * 14F, 6F);
            }
        }
    }

    private void dropMine(Vec3 from, Vec3 motion) {
        MineEntity mine = new MineEntity(PomkotsMechs.MINE.get(), this.level(), this);
        mine.setPos(local(from.x, from.y, from.z));
        mine.setNoGravity(false);
        mine.setExplosionScale(getMechData().grenadeExplosionScale);
        mine.setDeltaMovement(motion);
        this.level().addFreshEntity(mine);
    }

    private void swarm(int tick, LivingEntity target) {
        if (tick >= 13 && tick <= 28 && (tick - 13) % 3 == 0) {
            int volley = (tick - 13) / 3;
            for (int side = -1; side <= 1; side += 2) {
                missile(target, new Vec3(side * (4.9 + volley % 3 * 0.7), 11.2 + volley % 2, 1.4),
                        -10F - volley * 3, -side * (20F + volley * 7), 4F);
                if (this.getAiMode() >= AI_MODE_BATTLE_PHASE_3) {       // from above as well
                    missile(target, new Vec3(side * 5.5, 12.8, 0.4), -75F, -side * 30F, 7F);
                }
            }
        }
    }

    private void cannon(int tick, LivingEntity target) {
        if (tick == 17 || tick == 24 || tick == 31) {
            grenade(target, new Vec3(3.5, 12.9, 5), getMechData().grenadeDamage, 5, 0F);
        }
    }

    private void vertical(int tick, LivingEntity target) {
        if (tick >= 13 && tick <= 25 && (tick - 13) % 4 == 0) {
            for (int i = 0; i < 3; i++) {
                missile(target, new Vec3(-2.2 - i * 0.6, 12.8, 0.4), -80F, (i - 1) * 40F, 7F);
            }
        }
    }

    private void mines(int tick, LivingEntity target) {
        if (tick == 17) {
            for (int i = 0; i < 8; i++) {
                double angle = Math.PI / 4 * i + random.nextDouble() * 0.4;
                double distance = 12 + random.nextDouble() * 18;
                dropMine(new Vec3(i % 2 == 0 ? 3.3 : -3.3, 4, 2.4),
                        new Vec3(Math.cos(angle) * distance / 18, 0.55, Math.sin(angle) * distance / 18));
            }
        }
    }

    private void punch(int tick, LivingEntity target) {
        if (tick < 16) {
            closeIn(target, 7);
        }
        if (tick == 9 || tick == 17) {
            strike(8, 12, 0.6F, 5, 1);
        }
    }
}
