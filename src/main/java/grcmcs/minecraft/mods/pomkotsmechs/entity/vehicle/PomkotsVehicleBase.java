package grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle;

import grcmcs.minecraft.mods.pomkotsmechs.geo.PomkotsAnimationController;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.input.DriverInput;
import grcmcs.minecraft.mods.pomkotsmechs.client.particles.ParticleUtil;
import grcmcs.minecraft.mods.pomkotsmechs.config.BattleBalance;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.Pmvc01Entity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.equipment.LockTargets;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.equipment.action.Action;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.equipment.action.ActionController;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.equipment.action.ActionController2;
import grcmcs.minecraft.mods.pomkotsmechs.util.PilotMoveInput;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.state.AnimationTest;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.state.KeyFrameEvent;
import com.geckolib.cache.animation.keyframeevent.SoundKeyframeData;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;

import java.util.LinkedList;

public abstract class PomkotsVehicleBase extends LivingEntity implements GeoEntity, GeoAnimatable, PomkotsVehicle {
    public static final float DEFAULT_SCALE = 0.5f;

    public static AttributeSupplier.Builder createMobAttributes() {
        return LivingEntity.createLivingAttributes()
                .add(Attributes.ATTACK_KNOCKBACK)
                .add(Attributes.MAX_HEALTH, BattleBalance.MECH_HEALTH);
    }

    // ロボ君のアクションの状態（サーバと他クライアントにも同期する）
    public ActionController actionController = new ActionController2(this);

    // 搭乗してから操作開始するまでの間のティック
    protected short rideCoolTick = 0;

    protected boolean onGroundPrev = true;

    private float soundEffectVolume = -1;

    abstract protected String getMechName();

    public PomkotsVehicleBase(EntityType<? extends LivingEntity> entityType, Level world) {
        super(entityType, world);

        // PORT-NOTE(26.3): Entity.noCulling was removed; the vehicle renderers must return false from affectedByCulling() instead.
        this.setYRot(0F);

        if (this.isServerSide()) {
            this.setNoGravity(false);
        }

//        this.setSpeed(2);

        this.registerActions();
        this.setupProperties();
    }

    protected static final int ACT_EVASION = 0;
    protected static final int ACT_JUMP = 1;

    protected void registerActions() {
        this.actionController.registerAction(ACT_EVASION, new Action(15, 0, 10), ActionController.ActionType.BASE);
        this.actionController.registerAction(ACT_JUMP, new Action(10, 6, 4), ActionController.ActionType.BASE);
    }

    protected void setupProperties() {
        this.getAttribute(Attributes.STEP_HEIGHT).setBaseValue(2.0F);
    }

    private DriverInput prevDriverInput = new DriverInput((short)0);

    @Override
    public void tick() {
        this.updatePosHistory(this.position());
        this.soundEffectVolume = -1;

        if (!isClientSide() && !isVehicle() && isBoost()) {
            setBoost(false);
        }

        super.tick();

        this.actionController.tick();

        if (this.isAlive() && this.isVehicle() && this.canWork()) {
            if (rideCoolTick > 0) {
                rideCoolTick--;

            } else {
                chargeEnergy();

                // クライアントサイドの場合、キー入力をサーバサイドからとってくる
                if (isClientSide()) {
                    short b = (short) (int) this.entityData.get(DRIVER_INPUT);
                    driverInput = new DriverInput(b, prevDriverInput);
                } else if (driverInput != null){
                    driverInput = new DriverInput(driverInput.getStatus(),
                            driverInput.getFlightEvasionDirection(), prevDriverInput);
                }

                if (driverInput != null) {
                    this.applyPlayerInput(driverInput);
                }

                this.fireWeapons();
            }

        } else {
            this.setNoGravity(false);

        }

        this.prevDriverInput = this.driverInput;
        this.onGroundPrev = this.onGround();
    }

    public boolean canWork() {
        return true;
    }

    protected void applyPlayerInput(DriverInput driverInput) {
        getUserIntentionForDirectionFromKey(driverInput);

        this.applyPlayerInputWeapons(driverInput);
        this.applyPlayerInputBoost(driverInput);
        this.applyPlayerInputEvasion(driverInput);
        this.applyPlayerInputJump(driverInput);
        this.applyPlayerInputInAirActions(driverInput);
    }

    protected void applyPlayerInputWeapons(DriverInput driverInput) {
        //NOP
    }

    protected void applyPlayerInputBoost(DriverInput driverInput) {
        if (this.getDeltaMovement().z == 0 && this.getDeltaMovement().x == 0) {
            this.actionController.setBoost(false);
        }
    }

    protected void applyPlayerInputEvasion(DriverInput driverInput) {
        if (driverInput.isEvasionPressed() && this.actionController.getAction(ACT_EVASION).startAction()) {
            this.startEvasion();
            this.actionController.setBoost(true);
        }
    }

    protected void startEvasion() {
        if (isServerSide()) {
            Vec3 vel;
            if (forwardIntention == 0 && sidewayIntention == 0) {
                vel = new Vec3(0, 0, 1);
            } else {
                vel = new Vec3(sidewayIntention, 0, forwardIntention).normalize();
            }

            vel = vel.yRot((float) Math.toRadians((-1.0) * this.getYRot()));
            var distance = getHorizontalBoostAcceleration();
            vel = vel.scale(distance);

            this.push(vel.x, vel.y, vel.z);
        }
    }

    protected void applyPlayerInputJump(DriverInput driverInput) {
        if (driverInput.isJumpPressed() && this.onGround()) {
            this.actionController.getAction(ACT_JUMP).startAction();
        }
        if (this.actionController.getAction(ACT_JUMP).isOnFire()) {
            if (isServerSide()) {
                this.push(0, this.getJumpSpeed(), 0);
            }
        }
    }

    protected void applyPlayerInputInAirActions(DriverInput driverInput) {
        if (!this.onGround()) {
            if (driverInput.isJumpPressed()) {
                this.setNoGravity(true);

                if (!tryVerticalBoost()) {
                    if (isServerSide()) {
                        this.push(0, -0.18 * 0.9800000190734863D, 0);
                    }
                }
            } else if (isServerSide()){
                this.push(0, -0.18 * 0.9800000190734863D, 0);
            }
        } else {
            this.setNoGravity(false);
        }
    }

    protected boolean tryVerticalBoost() {
        if (useEnergy(5)) {
            if (isServerSide() && this.getDeltaMovement().y() < getVerticalBoostMaxSpeed()) {
                this.push(0, getVerticalBoostAcceleration(), 0);
                return true;
            }
        }
        return false;
    }

    protected void fireWeapons() {
        // NOP
    }

    protected float[] getShootingAngle(Entity bullet, boolean useLockTarget) {
        double xRot = 0;
        double yRot = 0;

        var lockTarget = (lockTargets.getLockTargetHard() != null)?lockTargets.getLockTargetHard():lockTargets.getLockTargetSoft();
        if (useLockTarget && lockTarget != null) {
            Vec3 positionA = bullet.position();
            // エンティティBの位置を取得
            Vec3 positionB = lockTarget instanceof grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.BossHitBoxEntity hitBox
                    ? hitBox.getStableAimPosition(false)
                    : lockTarget.getBoundingBox().getCenter();

            // エンティティAからエンティティBへの相対ベクトル
            double deltaX = positionB.x - positionA.x;
            double deltaY = positionB.y - positionA.y;
            double deltaZ = positionB.z - positionA.z;

            // 水平角度 (Yaw) の計算 (XZ平面上の角度)
            yRot = Math.toDegrees(Math.atan2(deltaZ, deltaX)) - 90.0; // 90度引いて北基準に

            // 垂直角度 (Pitch) の計算 (Y軸方向の角度)
            double distanceXZ = Math.sqrt(deltaX * deltaX + deltaZ * deltaZ); // 水平方向の距離
            xRot = -Math.toDegrees(Math.atan2(deltaY, distanceXZ)); // Y

        } else {
            var driver = this.getDrivingPassenger();
            var lookAngle = driver.getLookAngle();

            xRot = -Math.toDegrees(Math.asin(lookAngle.y)) - 7.5;
            yRot = Math.toDegrees(Math.atan2(lookAngle.z, lookAngle.x)) - 90.0;
        }

        return new float[]{(float)xRot, (float)yRot};
    }

    // これを有効にするときはsetSpeedもつける事。
    // ジャンプできなくなる問題は謎
    // Entity#isControlledByLocalInstanceに鍵がありそう
//    @Override
//    public LivingEntity getControllingPassenger() {
//        var passes = this.getPassengers();
//
//        if (passes.isEmpty()) {
//            return null;
//        } else {
//            for (var ent: passes) {
//                if (ent instanceof LivingEntity le) {
//                    return le;
//                }
//            }
//            return null;
//        }
//    }

    @Override
    public void travel(Vec3 pos) {
        if (isHeldStill()) {
            this.setDeltaMovement(Vec3.ZERO);
            return;
        }
        if (this.isAlive() && this.isVehicle() && this.canWork()) {
            var pilot = this.getDrivingPassenger();

            // ROTATE Vehicle
            this.setYRot(pilot.getYRot());
            this.yRotO = this.getYRot();
            this.setXRot(pilot.getXRot() * 0.5F);
            this.setRot(this.getYRot(), this.getXRot());
            this.setYBodyRot(this.getYRot());
            this.setYHeadRot(this.getYRot());

            // FIX(26.3): ServerPlayer.xxa/zza are never set in 26.3; read the pilot's client input instead
            float f = PilotMoveInput.strafe(pilot) * 0.5F;
            float f1 = PilotMoveInput.forward(pilot) * 0.5F;

            // BOOST
            if (this.actionController.isBoost()) {
                this.setSpeed(this.getRunSpeed());
            } else {
                this.setSpeed(this.getWalkSpeed());
            }

            this.needsSync = true;
            this.simulateTravel(new Vec3(f, pos.y, f1));
        } else {
            this.simulateTravel(pos);
        }
    }

    private int heldUntil;

    /** Called every tick by whatever holds this machine; it cannot move itself until that stops. */
    public void holdStill() {
        heldUntil = this.tickCount + 2;
    }

    protected boolean isHeldStill() {
        return this.tickCount < heldUntil;
    }

    protected void travelBypass(Vec3 pos) {
        this.simulateTravel(pos);
    }

    // FIX(26.3): 1.20.1 LivingEntity.aiStep called travel() on the client copy too (no controlling passenger -> not a
    // travelRidden case), so the travel() overrides snapped yaw/body/head to the pilot every client tick. 26.3 only calls
    // travel() on the simulating side (server), so call it here for the client copy as 1.20.1 did.
    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide() && !this.isLocalInstanceAuthoritative()) {
            this.travel(new Vec3(this.xxa, this.yya, this.zza));
        }
    }

    // FIX(26.3): 1.20.1 LivingEntity.travel only ran the physics when isControlledByLocalInstance(); 26.3 travel() has no
    // such check, so the vanilla physics must be skipped for the non-simulating client copy (see aiStep above).
    private void simulateTravel(Vec3 pos) {
        if (this.canSimulateMovement()) {
            super.travel(pos);
        }
    }

    protected float getWalkSpeed(){
        return 0.5F;
    }

    protected float getRunSpeed() {
        return 1.5F;
    }

    @Override protected float getFlyingSpeed() {
        if (isServerSide() && isNoGravity()) {
            if (this.actionController.isBoost()) {
                return 0.4f;
            } else {
                return 0.2f;
            }
        } else {
            return 0.02F;
        }
    }

    protected float getHorizontalBoostAcceleration() {
        return 0.475F * 15F;
    }

    protected float getVerticalBoostAcceleration() {
        return 0.3F;
    }

    protected float getVerticalBoostMaxSpeed() {
        return 0.7F;
    }

    protected float getJumpSpeed() {
        return 2F;
    }

    // PORT-NOTE(26.3): hurt() is final; the server path moved to hurtServer and the client-only effects to hurtClient
    // (only reached through hurtOrSimulate, e.g. client-side player attacks; mod code that called hurt() on the client no longer reaches it).
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource ds, float a) {
        if (ds.getEntity() != null && ds.getEntity().equals(this.getDrivingPassenger())) {
            return false;
        } else {
            return super.hurtServer(level, ds, a);
        }
    }

    @Override
    public boolean hurtClient(DamageSource ds) {
        if (ds.getEntity() != null && ds.getEntity().equals(this.getDrivingPassenger())) {
            return false;
        } else {
            if (!(this instanceof Pmvc01Entity)) {
                this.playSoundEffect(PomkotsMechs.SE_HIT_EVENT.get());
                ParticleUtil.addParticles(ds,this);
            }
            return super.hurtClient(ds);
        }
    }

    // FIX(26.3): 1.20.1 LivingEntity.handleDamageEvent (client, damage packet) ended with hurt(generic(), 0), which ran the
    // client branch of hurt() for every server-side hit (Pmvc01 wasHurtClient -> hit SE/sparks/HUD shake, SE_HIT_EVENT
    // for the other vehicles). 26.3 no longer does that, so call the client branch here with the same generic source.
    @Override
    public void handleDamageEvent(DamageSource source) {
        super.handleDamageEvent(source);
        if (this.level().isClientSide()) {
            this.hurtClient(this.damageSources().generic());
        }
    }

    /**
     * 乗り降りとか乗客関連の処理群
     */

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        if (passenger instanceof Player player) {
            if (player.isDeadOrDying()) {
                player.getAbilities().mayfly = true;
            }
            player.damageCooldownTime = 40; // FIX(26.3): i-frames (1.20.1 invulnerableTime); setInvulnerableTime now means full invulnerability
        }

        lockTargets.clearLockTargets();

        return new Vec3(this.getX(), this.getBoundingBox().maxY, this.getZ());        // -1.0 for less head bonk.
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (this.getDrivingPassenger() == null) {
            if (isServerSide() && player.getVehicle() == null) {
                player.setYRot(this.getYRot());
                player.setXRot(this.getXRot());
                player.startRiding(this);
            }

            this.rideCoolTick = 3;
            this.actionController.reset();

            return InteractionResult.SUCCESS;
        }

        return super.interact(player, hand, location);
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return this.getPassengers().isEmpty();
    }

    // 運転手さんを取得する（getControllingPassengerをオーバーライドするとなんか変な感じになるので独自メソッド）
    public LivingEntity getDrivingPassenger() {
        if (this.getPassengers().isEmpty()) {
            return null;
        }

        var driver = this.getPassengers().get(0);

        if (driver instanceof LivingEntity le) {
            return le;
        } else {
            return null;
        }
    }

    /**
     * アニメーション関連の処理群
     */

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new PomkotsAnimationController<PomkotsVehicleBase>("controller", 0, event -> {
            if (this.getDrivingPassenger() == null) {
                PomkotsAnimationController.forceAnimationReset(event.controller());
                return event.setAndContinue(RawAnimation.begin().thenPlayAndHold("animation." + getMechName() + ".idle"));
            }

            PlayState res = controllAnimationWeapons(event);

            if (res != null) {
                return res;
            }

            return controllAnimationBasicMove(event);
        }).setSoundKeyframeHandler(soundKeyframeEvent -> {
            this.registerAnimationSoundHandlers(soundKeyframeEvent);
        }));

        controllers.add(new PomkotsAnimationController<PomkotsVehicleBase>("fly", 1, event -> {
            return controllAnimationFlyingMotion(event);
        }).setSoundKeyframeHandler(soundKeyframeEvent -> {
            this.registerAnimationSoundHandlers(soundKeyframeEvent);
        }));

        controllers.add(new PomkotsAnimationController<PomkotsVehicleBase>("rotation", 0, event -> {
            return controllAnimationRotation(event);
        }));


        controllers.add(new PomkotsAnimationController<PomkotsVehicleBase>("boosters", 0, event -> {
            return event.setAndContinue(RawAnimation.begin().thenPlay("animation." + getMechName() + ".booster"));
        }));

        addExtraAnimationController(controllers);
    }

    protected PlayState controllAnimationWeapons(AnimationTest<PomkotsVehicleBase> event) {
        return event.setAndContinue(RawAnimation.begin().thenPlayAndHold("animation." + getMechName() + ".idle"));
    }

    protected PlayState controllAnimationBasicMove(AnimationTest<PomkotsVehicleBase> event) {
        if (this.actionController.getAction(ACT_JUMP).isInAction()) {
            if (this.actionController.getAction(ACT_JUMP).isOnStart()) {
                PomkotsAnimationController.forceAnimationReset(event.controller());
            }
            return event.setAndContinue(RawAnimation.begin().thenPlayAndHold("animation." + getMechName() + ".jump"));

        }

        if (event.isMoving()) {
            if (this.actionController.getAction(ACT_EVASION).isInAction()) {
                return event.setAndContinue(RawAnimation.begin().thenPlayAndHold("animation." + getMechName() + ".evasion"));
            } else if (this.actionController.isBoost()) {
                return event.setAndContinue(RawAnimation.begin().thenPlayAndHold("animation." + getMechName() + ".dash"));
            } else {
                if (this.isNoGravity()) {
                    return event.setAndContinue(RawAnimation.begin().thenPlayAndHold("animation." + getMechName() + ".idle"));
                } else {
                    return event.setAndContinue(RawAnimation.begin().thenLoop("animation." + getMechName() + ".walk"));
                }
            }
        } else {
            if (this.yRotO != this.getYRot()) {
                return event.setAndContinue(RawAnimation.begin().thenLoop("animation." + getMechName() + ".walk"));
            } else {
                PomkotsAnimationController.forceAnimationReset(event.controller());
                return event.setAndContinue(RawAnimation.begin().thenPlayAndHold("animation." + getMechName() + ".idle"));
            }
        }
    }

    protected PlayState controllAnimationFlyingMotion(AnimationTest<PomkotsVehicleBase> event) {
        if (justLanded(event.animatable())) {
            PomkotsAnimationController.forceAnimationReset(event.controller());
            return event.setAndContinue(RawAnimation.begin().thenPlay("animation." + getMechName() + ".onground"));
        } else if (event.animatable().onGround()) {
            return event.setAndContinue(RawAnimation.begin().thenPlayAndHold("animation." + getMechName() + ".nop"));
        } else {
            return event.setAndContinue(RawAnimation.begin().thenPlayAndHold("animation." + getMechName() + ".flylegs"));
        }
    }

    protected PlayState controllAnimationRotation(AnimationTest<PomkotsVehicleBase> event) {
        if (event.isMoving()) {
            if (this.isNoGravity() && !this.actionController.isBoost() && !this.actionController.getAction(ACT_EVASION).isInAction()) {
                if (this.forwardIntention > 0) {
                    return event.setAndContinue(RawAnimation.begin().thenPlayAndHold("animation." + getMechName() + ".frontfly"));
                } else if (forwardIntention < 0) {
                    return event.setAndContinue(RawAnimation.begin().thenPlayAndHold("animation." + getMechName() + ".backfly"));
                } else if (this.sidewayIntention < 0) {
                    return event.setAndContinue(RawAnimation.begin().thenPlayAndHold("animation." + getMechName() + ".rightfly"));
                } else if (sidewayIntention > 0) {
                    return event.setAndContinue(RawAnimation.begin().thenPlayAndHold("animation." + getMechName() + ".leftfly"));
                } else {
                    return event.setAndContinue(RawAnimation.begin().thenPlayAndHold("animation." + getMechName() + ".nop"));
                }
            } else {
                if (this.sidewayIntention < 0) {
                    return event.setAndContinue(RawAnimation.begin().thenPlayAndHold("animation." + getMechName() + ".right"));
                } else if (sidewayIntention > 0) {
                    return event.setAndContinue(RawAnimation.begin().thenPlayAndHold("animation." + getMechName() + ".left"));
                } else {
                    return event.setAndContinue(RawAnimation.begin().thenPlayAndHold("animation." + getMechName() + ".forward"));
                }
            }
        } else {
            if (!this.actionController.isInActionAll()) {
                PomkotsAnimationController.forceAnimationReset(event.controller());
            }
            return event.setAndContinue(RawAnimation.begin().thenPlayAndHold("animation." + getMechName() + ".nop"));
        }
    }

    protected void addExtraAnimationController(AnimatableManager.ControllerRegistrar controllers) {
        // NOP
    }

    protected void registerAnimationSoundHandlers(KeyFrameEvent<?, SoundKeyframeData> event) {
        // NOP
    }

    /**
     * キー入力関係の処理群
     */
    private DriverInput driverInput = new DriverInput((short)0);

    // PORT-NOTE(26.3): GeckoLib 5 removed SerializableDataTicket/setAnimData; the driver input bits are synced through vanilla entity data (no SHORT serializer, so INT).
    private static final EntityDataAccessor<Integer> DRIVER_INPUT =
            SynchedEntityData.defineId(PomkotsVehicleBase.class, EntityDataSerializers.INT);

    public void setDriverInput(DriverInput di) {
//        this.driverInput = new DriverInput(di.getStatus(), this.driverInput);
        this.driverInput = di;

        if (!level().isClientSide()) {
            this.entityData.set(DRIVER_INPUT, driverInput.getStatus() & 0xFFFF);
            if (di.isModeChangePressed()) {
                this.setMainMode(!this.isMainMode());
            }
        }
    }

    public DriverInput getDriverInput() {
        return this.driverInput;
    }

    /**
     * モード関係の処理群
     */
    private static final EntityDataAccessor<Boolean> MODE = SynchedEntityData.defineId(PomkotsVehicleBase.class, EntityDataSerializers.BOOLEAN);
    // PORT-NOTE(26.3): was defineId(Pmvc01Entity.class, ...). 26.3 stores synched data in an array sized by the id count of the
    // concrete class, so an id registered under Pmvc01Entity would overflow (or collide) in every other vehicle; registered under this class.
    protected static final EntityDataAccessor<Boolean> IS_BOOST = SynchedEntityData.defineId(PomkotsVehicleBase.class, EntityDataSerializers.BOOLEAN);

    /** Whether this machine's attacks may break terrain; set per machine by its pilot and saved with it. */
    private static final EntityDataAccessor<Boolean> BLOCK_DESTRUCTION = SynchedEntityData.defineId(PomkotsVehicleBase.class, EntityDataSerializers.BOOLEAN);

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MODE, true); // 初期値を設定
        builder.define(IS_BOOST, false); // 初期値を設定
        builder.define(BLOCK_DESTRUCTION, true);
        builder.define(DRIVER_INPUT, 0);
    }

    public boolean isBlockDestructionEnabled() {
        return this.entityData.get(BLOCK_DESTRUCTION);
    }

    public void setBlockDestructionEnabled(boolean enabled) {
        this.entityData.set(BLOCK_DESTRUCTION, enabled);
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean(PomkotsMechs.nbtName("BlockDestruction"), isBlockDestructionEnabled());
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setBlockDestructionEnabled(input.getBooleanOr(PomkotsMechs.nbtName("BlockDestruction"), true));
    }

    private void setMainMode(boolean value) {
        this.entityData.set(MODE, value);
    }

    public boolean isMainMode() {
        return this.entityData.get(MODE);
    }

    public boolean isSubMode() {
        return !this.entityData.get(MODE);
    }

    public boolean isBoost() {
        return this.entityData.get(IS_BOOST);
    }

    public void setBoost(boolean broken) {
        this.entityData.set(IS_BOOST, broken);
    }

    /**
     * タゲロック関係の処理群
     */
    protected LockTargets lockTargets = new LockTargets();

    @Override
    public LockTargets getLockTargets() {
        return lockTargets;
    }

    /**
     * エネルギー関係の処理群
     */
    private static final int MAX_ENERGY = 100;
    private int energy = MAX_ENERGY;

    public int getMaxEnergy () {
        return MAX_ENERGY;
    }

    public int getEnergy() {
        return this.energy;
    }

    protected void chargeEnergy() {
        if (this.energy + 2 > MAX_ENERGY) {
            this.energy = MAX_ENERGY;
        } else {
            this.energy += 2;
        }
    }

    protected boolean useEnergy(int dec) {
        if (this.energy - dec < 0) {
            this.energy = 0;
            return false;
        } else {
            this.energy -= dec;
            return true;
        }
    }

    /**
     * プロパティ系の処理群
     */
    @Override
    public boolean causeFallDamage(double f1, float f2, DamageSource damageSource) {
        return false;
    }

    @Override
    public ItemStack getItemBySlot(EquipmentSlot equipmentSlot) {
        return ItemStack.EMPTY;
    }

    @Override
    public void setItemSlot(EquipmentSlot equipmentSlot, ItemStack itemStack) {

    }

    @Override
    public HumanoidArm getMainArm() {
        return null;
    }

    // PORT-NOTE(26.3): getPassengersRidingOffset() was removed from Entity; kept as a plain method and applied by the
    // positionRider override below with the 1.20.1 formula (getY() + getPassengersRidingOffset() + passenger.getMyRidingOffset()).
    public double getPassengersRidingOffset() {
        return 2.5F;
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        if (this.hasPassenger(passenger)) {
            double y = this.getY() + this.getPassengersRidingOffset() + legacyMyRidingOffset(passenger);
            move.accept(passenger, this.getX(), y, this.getZ());
        }
    }

    /** 1.20.1 Entity#getMyRidingOffset: Player = -0.35, other entities used by the mod = 0. */
    public static double legacyMyRidingOffset(Entity passenger) {
        return passenger instanceof Player ? -0.35 : 0.0;
    }


    @Override
    public boolean isPushable() {
        return false;
    }

    /**
     * 座席関連の処理群
     */

    private Vec3 clientSeatPos = Vec3.ZERO;

    public void setClientSeatPos(Vec3 seatPos) {
        this.clientSeatPos = seatPos;
    }

    @Override
    public Vec3 getClientSeatPos(Entity passenger) {
        return this.clientSeatPos;
    }

    /**
     * 音声関連の処理群
     */
    protected void playSoundEffect(SoundEvent event) {
        this.playSoundEffect(event, 1.0F);
    }

    protected void playSoundEffect(SoundEvent event, float volume) {
        if (this.soundEffectVolume < 0) {
            this.soundEffectVolume = computeVolume(100);
        }

        if (this.soundEffectVolume > 0) {
            this.level().playLocalSound(this.getX(), this.getY(), this.getZ(), event, SoundSource.PLAYERS, volume * this.soundEffectVolume, 1.0F, false);
        }
    }

    public void playSoundPublic(SoundEvent event) {
        this.playSoundEffect(event);
    }

    private float computeVolume(double maxDistance) {
        // The sound is only played with playLocalSound, which does nothing on the server. Keep every client class behind
        // this check: a dedicated server crashes when it loads net.minecraft.client.Minecraft.
        if (!this.level().isClientSide()) return 0f;

        return grcmcs.minecraft.mods.pomkotsmechs.client.sound.LocalSoundVolume.compute(this, maxDistance);
    }

    @Override
    public void playStepSound(BlockPos blockPos, BlockState blockState) {
    }

    /**
     * そのほか
     */

    // よくわからんけどサーバとクライアントで位置情報に3tick分ぐらい差があるっぽい。その辺を無理やり対処するためにposの履歴を取っとく
    protected LinkedList<Vec3> posHistory = new LinkedList<Vec3>();

    private void updatePosHistory(Vec3 v) {
        var vec = new Vec3(v.x, v.y, v.z);

        if (posHistory.size() > 3) {
            posHistory.remove(0);
        }

        posHistory.add(vec);
    }

    protected boolean justLanded(Entity ent) {
//        return this.onGroundPrev != this.onGround();
        return ent.getDeltaMovement().y == 0 && (ent.yOld - ent.getY()) > 0.4;
    }

    // ユーザが縦に移動しようとしてるか横に移動しようとしてるか（速度じゃないので注意）
    protected float forwardIntention = 0;
    protected float sidewayIntention = 0;

    protected void getUserIntentionForDirectionFromKey(DriverInput driverInput) {
        if (driverInput.isForwardPressed()) {
            forwardIntention = 1;
        } else if (driverInput.isBackPressed()) {
            forwardIntention = -1;
        } else {
            forwardIntention = 0;
        }

        if (driverInput.isRightPressed()) {
            sidewayIntention = -1;
        } else if (driverInput.isLeftPressed()) {
            sidewayIntention = 1;
        } else {
            sidewayIntention = 0;
        }
    }

    protected boolean isSelf(Entity ent) {
        return ent.equals(this) || ent.equals(this.getDrivingPassenger());
    }


    protected boolean isServerSide() {
        return !isClientSide();
    }

    protected boolean isClientSide() {
        return this.level().isClientSide();
    }

    @Override
    public boolean shouldRenderDefaultHud(String hudName) {
        return false;
    }

    @Override
    public boolean shouldLockMulti(DriverInput driverInput) {
        return false;
    }

    @Override
    public boolean shouldLockWeak(DriverInput driverInput) {
        return false;
    }

    @Override
    public boolean shouldLockStrong(DriverInput driverInput) {
        return driverInput.isLockPressed();
    }

    @Override
    public boolean displayFireAnimation() {
        return false;
    }
}
