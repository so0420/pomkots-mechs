package grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.particles.ParticleUtil;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.GenericPomkotsMonster;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.MonsterAnimations;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.goal.BossAerialDiveGoal2;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.goal.BossDashAttackDrillGoal;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.goal.BossDashGoal;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.goal.BossPositioningGoal;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.goal.SimpleBossAttackGoal;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.ExplosionEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.custom.BulletGrenadeEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.custom.BulletGrenadeLargeEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.custom.MissileGenericEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.custom.ReusableLaserEmitter;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.PomkotsVehicleBase;
import grcmcs.minecraft.mods.pomkotsmechs.geo.PomkotsAnimationController;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.BasePartsItem;
import grcmcs.minecraft.mods.pomkotsmechs.util.Utils;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

/**
 * Shared behaviour of the walking PMB09-PMB13 machines: the common animation set (scripts/mechgen/anims.py), movement
 * goals, the death sequence and helpers for the attacks. Local offsets are (left, up, forward) in blocks.
 */
public abstract class HumanoidBossEntity extends BaseBossEntity {
    private static final int DEATH_TICKS = 60;
    private static final double LUNGE_SPEED = 1.2;
    /** Share of the maximum health that has to be dealt during a hold to break it. */
    private static final float GRAB_BREAK_SHARE = 0.03F;

    private static final EntityDataAccessor<Integer> HELD =
            SynchedEntityData.defineId(HumanoidBossEntity.class, EntityDataSerializers.INT);
    private static final List<EntityDataAccessor<ItemStack>> WEAPONS = List.of(weaponSlot(), weaponSlot(), weaponSlot(), weaponSlot());
    private static final String[] WEAPON_NBT = {PomkotsMechs.nbtName("RightHandWeapon"), PomkotsMechs.nbtName("LeftHandWeapon"),
            PomkotsMechs.nbtName("RightShoulderWeapon"), PomkotsMechs.nbtName("LeftShoulderWeapon")};

    private static EntityDataAccessor<ItemStack> weaponSlot() {
        return SynchedEntityData.defineId(HumanoidBossEntity.class, EntityDataSerializers.ITEM_STACK);
    }

    private final Map<String, int[]> replacedAttacks = new HashMap<>();
    private float heldDamage;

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
                return event.setAndContinue(movementAnimation(event.isMoving()));
            }).setSoundKeyframeHandler(this::playSounds);

    protected HumanoidBossEntity(EntityType<? extends GenericPomkotsMonster> entityType, Level world) {
        super(entityType, world);
        this.alwaysLookAtTarget = false;

        actionController.registerAction("onground", new BossActionController.BossAction(20, 15, this::landing));
        actionController.registerAction("onsmalldown", new BossActionController.BossAction(20, 15, action -> { }));

        double speed = getMechData().speed;
        double[] range = preferredRange();
        this.registerActionGoal(new BossPositioningGoal(this, speed, range[0], range[1]), AI_MODE_ALL, 10);
        this.registerActionGoal(new BossAerialDiveGoal2(this, 10, 3, 3, 3, 20, 100), AI_MODE_ALL, 10);
        this.registerActionGoal(new BossDashGoal(this, speed * 4, 15.0, 40, 20, 30, 0.3) {
            /** Machines that fight at range only dash to catch up. */
            @Override
            public boolean canUseInternal() {
                return super.canUseInternal() && (range[0] <= 0 || distanceToTarget() > range[1]);
            }

            @Override
            protected void followUp(int dashTimer) {
                actionController.getAction(dashFollowUp()).tryAction();
            }
        }, AI_MODE_ALL, 15);
        this.registerAttacks();
        this.registerWeaponAttacks();
        this.setNoGravity(false);
    }

    /** Called from the constructor: subclasses must not rely on their own fields here. */
    protected abstract void registerAttacks();

    /** Name of the close-range attack that ends a dash. */
    protected abstract String dashFollowUp();

    /** Distance band {near, far} the machine tries to fight in. Called from the constructor. */
    protected double[] preferredRange() {
        return new double[]{0, 12};
    }

    /** Height of the raised arms in blocks. */
    protected double armHeight() {
        return 10.3;
    }

    protected double distanceToTarget() {
        LivingEntity target = this.getTarget();
        return target == null ? Double.MAX_VALUE : this.distanceTo(target);
    }

    // Attack set-up ================================================================================================

    /** One attack: the animation of the same name starts on tick 1, tick n plays (n - 1) / 20 s into it. */
    protected void attack(String name, int cool, int ticks, int[] phases, float minDistance, float maxDistance,
                          int weight, boolean keepAiming, Attack attack) {
        attack(name, cool, ticks, 1, phases, minDistance, maxDistance, weight, keepAiming, attack);
    }

    protected void attack(String name, int cool, int ticks, int repeat, int[] phases, float minDistance,
                          float maxDistance, int weight, boolean keepAiming, Attack attack) {
        attack(name, cool, ticks, repeat, phases, minDistance, maxDistance, weight, keepAiming,
                () -> !isReplacedByWeapon(name), attack);
    }

    private void attack(String name, int cool, int ticks, int repeat, int[] phases, float minDistance, float maxDistance,
                        int weight, boolean keepAiming, BooleanSupplier available, Attack attack) {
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
        this.registerActionGoal(new SimpleBossAttackGoal(action, this, keepAiming, repeat, keepAiming) {
                    @Override
                    public boolean canUseInternal() {
                        return super.canUseInternal() && available.getAsBoolean();
                    }
                }, phases, minDistance, maxDistance, weight);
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
                boolean overshot = toTarget.horizontalDistance() > 9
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
        AABB area = new AABB(centre, centre).inflate(radius, 0, radius).expandTowards(0, 15, 0).expandTowards(0, -4, 0);
        for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, area, this::isStrikeTarget)) {
            double reach = radius + victim.getBbWidth() * 0.5;
            if (victim.position().subtract(centre).horizontalDistanceSqr() > reach * reach) {
                continue;
            }
            victim.hurt(this.damageSources().mobAttack(this), getMechData().meleeDamage * damageRate);
            // made for machines: someone on foot would be thrown out of sight
            double force = victim instanceof PomkotsVehicleBase ? 1 : 0.4;
            victim.setDeltaMovement(victim.getDeltaMovement()
                    .add(Utils.computeRadialKnockback(centre, victim, radius, knockback * force, lift * force)));
            victim.needsSync = true;
        }
        dust(centre, radius);
    }

    /** Not the machine itself, and not a pilot: the blow lands on the mech around them. */
    boolean isStrikeTarget(LivingEntity entity) {
        return entity != this && entity.isAlive() && !(entity instanceof BossHitBoxEntity)
                && !Utils.isRidingPomkotsVehicle(entity);
    }

    /** Lunges at the target during the wind-up of a blow, so that a step aside is not enough to get away. */
    protected void closeIn(LivingEntity target, double reach) {
        this.rotateToTarget(target);
        Vec3 toTarget = target.position().subtract(this.position()).multiply(1, 0, 1);
        double distance = toTarget.length();
        if (distance > reach) {
            Vec3 step = toTarget.scale(Math.min(distance - reach, LUNGE_SPEED) / distance);
            this.setDeltaMovement(step.x, this.getDeltaMovement().y, step.z);
        }
    }

    // Grab =========================================================================================================

    /** Reaches out, holds whoever is caught in front of its chest, crushes them and throws them away. */
    protected void grabAttack(int[] phases, int weight) {
        attack("grab", 160, 30, phases, 0, 26, weight, false, this::reachOut);
        scriptedAction("hold", 60, this::crush);
    }

    private void reachOut(int tick, LivingEntity target) {
        if (tick < 16) {
            closeIn(target, 5);
        }
        if (tick < 11 || tick > 18) {
            return;
        }
        Entity caught = target;
        if (target.getVehicle() != null) {
            if (target.getRootVehicle() instanceof PomkotsVehicleBase mech) {
                caught = mech;
            } else {
                target.stopRiding();
            }
        }
        Vec3 offset = caught.position().subtract(this.position());
        if (offset.horizontalDistance() < 8 + caught.getBbWidth() * 0.5 && offset.y > -5 && offset.y < 14) {
            heldDamage = 0;
            this.entityData.set(HELD, caught.getId());
            this.actionController.getAction("grab").stopAction();
            this.actionController.getAction("hold").startAction();
            this.level().playSound(null, caught.blockPosition(), PomkotsMechs.SE_GASHAN.get(), SoundSource.HOSTILE, 3F, 0.7F);
        }
    }

    private void crush(int tick, LivingEntity target) {
        if (!(getHeld() instanceof LivingEntity held)) {
            return;
        }
        if (tick == 14 || tick == 24 || tick == 34) {
            crushDamage(held, 0.25F);
        } else if (tick == 44) {
            crushDamage(held, 0.6F);
            release();
            held.setDeltaMovement(Vec3.directionFromRotation(0, this.getYRot()).scale(2.2).add(0, 0.7, 0));
            held.needsSync = true;
            if (held instanceof ServerPlayer player) {
                player.connection.send(new ClientboundSetEntityMotionPacket(player));
            }
        }
    }

    private void crushDamage(LivingEntity held, float rate) {
        held.damageCooldownTime = 0;
        held.hurt(this.damageSources().mobAttack(this), getMechData().meleeDamage * rate);
        ((ServerLevel) this.level()).sendParticles(ParticleTypes.ELECTRIC_SPARK, held.getX(),
                held.getY() + held.getBbHeight() * 0.5, held.getZ(), 40, 1.2, 1.2, 1.2, 0.6);
        this.level().playSound(null, held.blockPosition(), PomkotsMechs.SE_IMPACT_2.get(), SoundSource.HOSTILE, 2F, 0.8F);
    }

    private @Nullable Entity getHeld() {
        int id = this.entityData.get(HELD);
        return id < 0 ? null : this.level().getEntity(id);
    }

    private void release() {
        this.entityData.set(HELD, -1);
    }

    /**
     * Keeps the victim in the hands. Mechs are moved by the server; a player on foot moves on their own client, which
     * therefore runs the same code from the synchronized id.
     */
    private void carryHeld() {
        if (this.entityData.get(HELD) < 0) {
            return;
        }
        Entity held = getHeld();
        if (this.level().isClientSide()) {
            if (held == null || !held.isLocalInstanceAuthoritative()) {
                return;
            }
        } else if (held == null || !held.isAlive() || held.isSpectator() || !this.isAlive()
                || !this.actionController.getAction("hold").isInAction()) {
            release();
            return;
        }
        Vec3 grip = local(0, armHeight() - held.getBbHeight() * 0.5, 4.2 + held.getBbWidth() * 0.5);
        Vec3 step = grip.subtract(held.position());
        held.setPos(held.position().add(step.length() > 3 ? step.normalize().scale(3) : step));
        held.setDeltaMovement(Vec3.ZERO);
        held.resetFallDistance();
        if (held instanceof PomkotsVehicleBase mech) {
            mech.holdStill();
        }
    }

    /** Enough damage makes the machine let go and stagger. */
    @Override
    protected void actuallyHurt(ServerLevel level, DamageSource source, float amount) {
        float before = this.getHealth();
        super.actuallyHurt(level, source, amount);
        if (this.entityData.get(HELD) >= 0 && this.isAlive()) {
            heldDamage += before - this.getHealth();
            if (heldDamage >= this.getMaxHealth() * GRAB_BREAK_SHARE) {
                release();
                this.onSmallDown();
            }
        }
    }

    // Mounted mech weapons =========================================================================================

    /** The given attack belongs to these mounts and makes way when one of them carries a mech weapon. */
    protected void replacedBy(String attack, int... slots) {
        replacedAttacks.put(attack, slots);
    }

    private boolean isReplacedByWeapon(String attack) {
        int[] slots = replacedAttacks.get(attack);
        if (slots != null) {
            for (int slot : slots) {
                if (!getWeapon(slot).isEmpty()) {
                    return true;
                }
            }
        }
        return false;
    }

    public ItemStack getWeapon(int slot) {
        return this.entityData.get(WEAPONS.get(slot));
    }

    public void setWeapon(int slot, ItemStack stack) {
        this.entityData.set(WEAPONS.get(slot), stack.copyWithCount(stack.isEmpty() ? 0 : 1));
    }

    private void registerWeaponAttacks() {
        String[] ranged = {"aim_right", "aim_left", "shoulder_right", "shoulder_left"};
        for (int i = 0; i < BossArmament.SLOTS; i++) {
            int slot = i;
            attack(ranged[slot], 50, BossArmament.FIRE_TICKS, 1, AI_MODE_ALL, 0, -1, 30, true,
                    () -> canFire(slot), (tick, target) -> fireWeapon(slot, tick, target));
            if (slot < BossArmament.RIGHT_SHOULDER) {
                attack(slot == BossArmament.RIGHT_HAND ? "swing_right" : "swing_left", 40, 30, 1, AI_MODE_ALL, 0, 22, 35,
                        false, () -> isMelee(slot), this::swing);
            }
        }
        // shoulder blades are swung by leaning into the target
        attack("swing_shoulder", 60, 30, 1, AI_MODE_ALL, 0, 22, 25, false,
                () -> isMelee(BossArmament.RIGHT_SHOULDER) || isMelee(BossArmament.LEFT_SHOULDER), this::swing);
        attack("volley", 160, BossArmament.FIRE_TICKS, 1, FROM_PHASE_2, 0, -1, 45, true,
                () -> firingSlots() >= 2, (tick, target) -> {
                    for (int slot = 0; slot < BossArmament.SLOTS; slot++) {
                        if (canFire(slot)) {
                            fireWeapon(slot, tick, target);
                        }
                    }
                });
    }

    private boolean isMelee(int slot) {
        return BossArmament.kindOf(getWeapon(slot)) == BossArmament.Kind.MELEE;
    }

    private boolean canFire(int slot) {
        BossArmament.Kind kind = BossArmament.kindOf(getWeapon(slot));
        return kind != null && kind != BossArmament.Kind.MELEE && kind.reaches(distanceToTarget());
    }

    private int firingSlots() {
        int count = 0;
        for (int slot = 0; slot < BossArmament.SLOTS; slot++) {
            count += canFire(slot) ? 1 : 0;
        }
        return count;
    }

    private void fireWeapon(int slot, int tick, LivingEntity target) {
        BossArmament.Kind kind = BossArmament.kindOf(getWeapon(slot));
        if (kind != null) {
            BossArmament.fire(this, slot, kind, tick, target);
        }
    }

    private void swing(int tick, LivingEntity target) {
        if (tick < 12) {
            closeIn(target, 7);
        } else if (tick == 12) {
            strike(9, 13, 1.2F, 7, 1.5);
        }
    }

    /** Creative players hang a weapon on the boss by using it on the boss; sneaking picks the other side or, empty-handed, strips it. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack used = player.getItemInHand(hand);
        boolean weapon = used.getItem() instanceof BasePartsItem.Weapon;
        if (hand != InteractionHand.MAIN_HAND || !player.hasInfiniteMaterials()
                || !weapon && !(used.isEmpty() && player.isSecondaryUseActive())) {
            return super.mobInteract(player, hand);
        }
        if (this.level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (weapon) {
            int first = BossArmament.isShoulderWeapon(used) ? BossArmament.RIGHT_SHOULDER : BossArmament.RIGHT_HAND;
            boolean second = player.isSecondaryUseActive() || !getWeapon(first).isEmpty() && getWeapon(first + 1).isEmpty();
            int slot = first + (second ? 1 : 0);
            setWeapon(slot, used);
            player.sendSystemMessage(Component.translatable("message.pomkotsmechs.boss_weapon.mounted", used.getHoverName(),
                    Component.translatable("message.pomkotsmechs.boss_weapon.slot" + slot)));
        } else {
            for (int slot = 0; slot < BossArmament.SLOTS; slot++) {
                setWeapon(slot, ItemStack.EMPTY);
            }
            player.sendSystemMessage(Component.translatable("message.pomkotsmechs.boss_weapon.removed"));
        }
        this.level().playSound(null, this.blockPosition(), PomkotsMechs.SE_GASHAN.get(), SoundSource.HOSTILE, 2F, 1F);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        WEAPONS.forEach(slot -> builder.define(slot, ItemStack.EMPTY));
        builder.define(HELD, -1);
    }

    @Override
    public void addAdditionalSaveData(ValueOutput compound) {
        super.addAdditionalSaveData(compound);
        for (int slot = 0; slot < BossArmament.SLOTS; slot++) {
            if (!getWeapon(slot).isEmpty()) {
                compound.store(WEAPON_NBT[slot], ItemStack.CODEC, getWeapon(slot));
            }
        }
    }

    @Override
    public void readAdditionalSaveData(ValueInput compound) {
        super.readAdditionalSaveData(compound);
        this.setNoGravity(false);        // saved in the middle of an air attack, which does not go on after loading
        for (int slot = 0; slot < BossArmament.SLOTS; slot++) {
            setWeapon(slot, compound.read(WEAPON_NBT[slot], ItemStack.CODEC).orElse(ItemStack.EMPTY));
        }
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
        Vec3 from = muzzleFor(target, muzzle);
        shell.setPos(local(from.x, from.y, from.z));
        float[] angle = Utils.getShootingAngle(shell, target, true);
        shell.shootFromRotation(shell, angle[0], angle[1], this.getFallFlyingTicks(), getMechData().bulletSpeed, spread);
        this.level().addFreshEntity(shell);
        muzzleFlash(muzzle, 50D);
    }

    /** A target closer than the muzzle would be shot at backwards: pulls the muzzle in front of it. */
    Vec3 muzzleFor(LivingEntity target, Vec3 muzzle) {
        double reach = target.position().subtract(this.position()).dot(Vec3.directionFromRotation(0, this.getYRot()));
        return new Vec3(muzzle.x, muzzle.y, Mth.clamp(reach - 3, Math.min(0, muzzle.z), muzzle.z));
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
        Vec3 from = muzzleFor(target, muzzle);
        ReusableLaserEmitter.pulse((ServerLevel) this.level(), this, local(from.x, from.y, from.z),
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
        this.carryHeld();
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
        this.playDestroyedSound(5F, 0.8F);
    }

    // Animation ====================================================================================================

    private RawAnimation movementAnimation(boolean moving) {
        if (this.getAiMode() == AI_MODE_INACTIVE && !this.isInactiveStanding()) {
            return MonsterAnimations.PMB_INACTIVE;
        }
        if (this.isNoGravity()) {
            return MonsterAnimations.PMB_FLY;
        }
        if (!moving) {
            return MonsterAnimations.PMB_IDLE;
        }
        return switch (getDominantMoveDirection()) {
            case LEFT -> MonsterAnimations.PMB_WALK_LEFT;
            case RIGHT -> MonsterAnimations.PMB_WALK_RIGHT;
            default -> MonsterAnimations.PMB_WALK;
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
