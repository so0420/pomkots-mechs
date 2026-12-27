package grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.particles.ParticleUtil;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.GenericPomkotsMonster;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.goal.BossAerialDiveGoal2;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.goal.BossDashAttackDrillGoal;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.goal.BossDashGoal;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.goal.SimpleBossAttackGoal;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.goal.SimpleBossWalkGoal;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.ExplosionEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.custom.BulletGrenadeEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.custom.BulletGrenadeLargeEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.custom.MissileGenericEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.custom.ReusableLaserEmitter;
import grcmcs.minecraft.mods.pomkotsmechs.geo.PomkotsAnimationController;
import grcmcs.minecraft.mods.pomkotsmechs.util.Utils;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Shared behaviour of the walking PMB09-PMB12 machines: the common animation set (scripts/mechgen/anims.py), movement
 * goals, the death sequence and helpers for the attacks. Local offsets are (left, up, forward) in blocks.
 */
public abstract class HumanoidBossEntity extends BaseBossEntity {
    private static final int DEATH_TICKS = 60;

    protected static final int[] FROM_PHASE_2 = {AI_MODE_BATTLE_PHASE_2, AI_MODE_BATTLE_PHASE_3, AI_MODE_BATTLE_PHASE_4};
    protected static final int[] FROM_PHASE_3 = {AI_MODE_BATTLE_PHASE_3, AI_MODE_BATTLE_PHASE_4};

    @FunctionalInterface
    protected interface Attack {
        void tick(int tick, LivingEntity target);
    }

    private final AnimationController<HumanoidBossEntity> trigger =
            new PomkotsAnimationController<HumanoidBossEntity>("action_controller", 3, state -> PlayState.STOP)
                    .triggerableAnim("jump", play("jump").thenLoop(id("fly")))
                    .triggerableAnim("onground", play("onground"))
                    .triggerableAnim("dash", play("dash1").thenLoop(id("dash2")))
                    .triggerableAnim("dash_attack", play("dash_attack1").thenLoop(id("dash_attack2")))
                    .triggerableAnim("stop", play("stop"))
                    .triggerableAnim("boot", play("boot"))
                    .triggerableAnim("on_stun", play("hurt").thenPlayAndHold(id("down")))
                    .triggerableAnim("off_stun", play("up"))
                    .triggerableAnim("on_small_down", play("hurt"))
                    .triggerableAnim("death", RawAnimation.begin().thenPlayAndHold(id("death")))
                    .setSoundKeyframeHandler(this::playSounds);

    private final AnimationController<HumanoidBossEntity> base =
            new PomkotsAnimationController<HumanoidBossEntity>("basic_move", 4, event -> {
                if (this.trigger.isPlayingTriggeredAnimation()) {
                    PomkotsAnimationController.forceAnimationReset(event.controller());
                    return PlayState.STOP;
                }
                return event.setAndContinue(RawAnimation.begin().thenLoop(id(movementAnimation(event.isMoving()))));
            }).setSoundKeyframeHandler(this::playSounds);

    protected HumanoidBossEntity(EntityType<? extends GenericPomkotsMonster> entityType, Level world) {
        super(entityType, world);
        this.alwaysLookAtTarget = false;

        actionController.registerAction("onground", new BossActionController.BossAction(20, 15, this::landing));
        actionController.registerAction("onsmalldown", new BossActionController.BossAction(20, 15, action -> { }));

        double speed = getMechData().speed;
        this.registerActionGoal(new SimpleBossWalkGoal(this, getMechData().speed, 10), AI_MODE_ALL, 10);
        this.registerActionGoal(new BossAerialDiveGoal2(this, 10, 3, 3, 3, 20, 100), AI_MODE_ALL, 10);
        this.registerActionGoal(new BossDashGoal(this, speed * 4, 15.0, 40, 20, 30, 0.3) {
            @Override
            protected void followUp(int dashTimer) {
                actionController.getAction(dashFollowUp()).tryAction();
            }
        }, AI_MODE_ALL, 15);
        this.registerAttacks();
        this.setNoGravity(false);
    }

    /** Called from the constructor: subclasses must not rely on their own fields here. */
    protected abstract void registerAttacks();

    /** Name of the close-range attack that ends a dash. */
    protected abstract String dashFollowUp();

    // Attack set-up ================================================================================================

    /** One attack: the animation of the same name starts on tick 1, tick n plays (n - 1) / 20 s into it. */
    protected void attack(String name, int cool, int ticks, int[] phases, float minDistance, float maxDistance,
                          int weight, boolean keepAiming, Attack attack) {
        attack(name, cool, ticks, 1, phases, minDistance, maxDistance, weight, keepAiming, attack);
    }

    protected void attack(String name, int cool, int ticks, int repeat, int[] phases, float minDistance,
                          float maxDistance, int weight, boolean keepAiming, Attack attack) {
        trigger.triggerableAnim(name, repeat > 1 ? RawAnimation.begin().thenPlayXTimes(id(name), repeat) : play(name));
        var action = new BossActionController.BossAction(cool, ticks, current -> {
            LivingEntity target = this.getTarget();
            if (this.level().isClientSide() || target == null || !this.isAlive()) {
                return;
            }
            if (current.onStartOfAction() && current.isFirstLoop()) {
                this.triggerAnim("action_controller", name);
            }
            attack.tick(current.currentActionTick, target);
        });
        actionController.registerAction(name, action);
        this.registerActionGoal(new SimpleBossAttackGoal(action, this, keepAiming, repeat, keepAiming),
                phases, minDistance, maxDistance, weight);
    }

    /** An animated action that is started by code instead of a goal. */
    protected void scriptedAction(String name, int ticks, Attack attack) {
        trigger.triggerableAnim(name, play(name));
        actionController.registerAction(name, new BossActionController.BossAction(0, ticks, current -> {
            if (this.level().isClientSide() || !this.isAlive()) {
                return;
            }
            if (current.onStartOfAction()) {
                this.triggerAnim("action_controller", name);
            }
            attack.tick(current.currentActionTick, this.getTarget());
        }));
    }

    protected void chargeAttack(int[] phases, int weight) {
        this.registerActionGoal(new BossDashAttackDrillGoal(this, getMechData().speed * 4, 15.0, 40, 15, 30, 0.3) {
            /** Runs through the target, but brakes soon after instead of leaving the battlefield. */
            @Override
            public boolean canContinueToUse() {
                Vec3 toTarget = target == null ? Vec3.ZERO : target.position().subtract(mob.position());
                boolean overshot = toTarget.horizontalDistance() > 25
                        && toTarget.dot(Vec3.directionFromRotation(0, mob.getYRot())) < 0;
                return super.canContinueToUse() && !overshot;
            }
        }, phases, weight);
    }

    private static String id(String animation) {
        return "animation.pmb." + animation;
    }

    private static RawAnimation play(String animation) {
        return RawAnimation.begin().thenPlay(id(animation));
    }

    // Attack helpers ===============================================================================================

    protected Vec3 local(double left, double up, double forward) {
        return new Vec3(left, up, forward).yRot((float) Math.toRadians(-this.getYRot())).add(this.position());
    }

    protected void muzzleFlash(Vec3 muzzle, double size) {
        ParticleUtil.spawnAttachedMuzzleFlash((ServerLevel) this.level(), this, size, muzzle);
    }

    /** Blow that hits everything around a point in front of the machine. */
    protected void strike(double forward, double radius, float damageRate, double knockback, double lift) {
        Vec3 centre = local(0, 0, forward);
        Utils.doCircleAoeDamageAndKnockback(this.level(), this, centre, radius,
                getMechData().meleeDamage * damageRate, knockback, lift);
        dust(centre, radius);
    }

    protected void dust(Vec3 centre, double radius) {
        ((ServerLevel) this.level()).sendParticles(
                new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState()),
                centre.x, centre.y + 0.4, centre.z, 120, radius * 0.45, 0.4, radius * 0.45, 0.3);
    }

    protected void grenade(LivingEntity target, Vec3 muzzle, float damage, int explosionScale, float spread) {
        BulletGrenadeEntity shell = new BulletGrenadeEntity(PomkotsMechs.BULLET_GRENADE.get(), this.level(), this, damage);
        shell.setNoGravity(true);
        shell.setExplosionScale(explosionScale);
        shell.setStunPoint(4);
        shell.setPos(local(muzzle.x, muzzle.y, muzzle.z));
        float[] angle = Utils.getShootingAngle(shell, target, true);
        shell.shootFromRotation(shell, angle[0], angle[1], this.getFallFlyingTicks(), getMechData().bulletSpeed, spread);
        this.level().addFreshEntity(shell);
        muzzleFlash(muzzle, 50D);
    }

    /** Heavy shell dropping onto a spot from high above. */
    protected void fallingShell(Vec3 spot, float damage) {
        BulletGrenadeLargeEntity shell = new BulletGrenadeLargeEntity(PomkotsMechs.BULLET_GRENADE_LARGE.get(), this.level(), this, damage);
        shell.setNoGravity(true);
        shell.setExplosionScale(5);
        shell.setPos(spot.add(0, 48, 0));
        shell.setDeltaMovement(0, -2.4, 0);
        this.level().addFreshEntity(shell);
    }

    /** pitch null: straight at the target, otherwise the launch pitch (-90 is up). turnRate: homing, degrees per tick. */
    protected void missile(LivingEntity target, Vec3 muzzle, Float pitch, float yawOffset, float turnRate) {
        float speed = getMechData().missileSpeed * 2;
        MissileGenericEntity missile = new MissileGenericEntity(PomkotsMechs.MISSILE_GENERIC.get(), this.level(), this,
                target, getMechData().missileDamage, speed);
        missile.setMaxRotationAnglePerTick(turnRate);
        missile.setPos(local(muzzle.x, muzzle.y, muzzle.z));
        float[] angle = Utils.getShootingAngle(missile, target, true);
        missile.shootFromRotation(this, pitch == null ? angle[0] : pitch, angle[1] + yawOffset,
                this.getFallFlyingTicks(), speed, 0F);
        this.level().addFreshEntity(missile);
    }

    protected void laserPulse(LivingEntity target, Vec3 muzzle, float width, float damage, int explosionScale) {
        ReusableLaserEmitter.pulse((ServerLevel) this.level(), this, local(muzzle.x, muzzle.y, muzzle.z),
                target.position().add(0, target.getBbHeight() * 0.4, 0), width, 120F, damage, 8, explosionScale);
    }

    // Phases, reactions ============================================================================================

    private void landing(BossActionController.BossAction action) {
        if (action.onStartOfAction() && !this.level().isClientSide()) {
            this.triggerAnim("action_controller", "onground");
            Utils.doCircleAoeDamageAndKnockback(this.level(), this, this.position(), 12,
                    getMechData().meleeDamage * 0.5F, 4, 1);
            dust(this.position(), 12);
        }
    }

    @Override
    protected void onStun() {
        this.triggerAnim("action_controller", "on_stun");
    }

    @Override
    protected void offStun() {
        this.triggerAnim("action_controller", "off_stun");
    }

    @Override
    protected void onSmallDown() {
        this.actionController.reset();
        this.actionController.getAction("onsmalldown").startAction();
        this.triggerAnim("action_controller", "on_small_down");
    }

    @Override
    public void boot() {
        super.boot();
        this.triggerAnim("action_controller", "boot");
    }

    @Override
    public void tick() {
        if (this.firstTick && this.isServerSide()) {
            this.registerAdditionalHitBox(new BossHitBoxEntity(PomkotsMechs.HITBOX_PMB03.get(), this.level(), this));
        }
        super.tick();
    }

    /** Kneels and burns for three seconds before it blows up. */
    @Override
    protected void tickDeath() {
        ++this.deathTime;
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        if (this.deathTime == 1) {
            this.actionController.reset();
            this.setNoGravity(false);
            this.triggerAnim("action_controller", "death");
        }
        if (this.deathTime % 6 == 0) {
            level.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY() + 8, this.getZ(), 3, 2.5, 4, 2.5, 0);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY() + 8, this.getZ(), 25, 2.5, 4, 2.5, 0.05);
        }
        if (this.deathTime >= DEATH_TICKS) {
            this.onDeathFinished(level);
            this.remove(RemovalReason.KILLED);
        }
    }

    protected void onDeathFinished(ServerLevel level) {
        ExplosionEntity explosion = new ExplosionEntity(PomkotsMechs.EXPLOSION.get(), level);
        explosion.setPos(this.position());
        level.addFreshEntity(explosion);
    }

    // Animation ====================================================================================================

    private String movementAnimation(boolean moving) {
        if (this.getAiMode() == AI_MODE_INACTIVE && !this.isInactiveStanding()) {
            return "inactive";
        }
        if (this.isNoGravity()) {
            return "fly";
        }
        if (!moving) {
            return "idle";
        }
        return switch (getDominantMoveDirection()) {
            case LEFT -> "walk_left";
            case RIGHT -> "walk_right";
            default -> "walk";
        };
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(base);
        controllers.add(trigger);
    }

    @Override
    protected void applyPlayerControll() {
    }
}
