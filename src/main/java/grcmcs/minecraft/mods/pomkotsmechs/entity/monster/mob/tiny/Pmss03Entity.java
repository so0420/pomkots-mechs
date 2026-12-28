package grcmcs.minecraft.mods.pomkotsmechs.entity.monster.mob.tiny;

import net.minecraft.server.level.ServerLevel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.MonsterAnimations;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.GenericPomkotsMonster;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.mob.tiny.goal.MeleeAttackGoal2;
import grcmcs.minecraft.mods.pomkotsmechs.util.Utils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.state.KeyFrameEvent;
import com.geckolib.cache.animation.keyframeevent.SoundKeyframeData;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;

public class Pmss03Entity extends BaseTinyMonsterEntity implements GeoEntity, GeoAnimatable {

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    public static final float DEFAULT_SCALE = 1.0f;

    private static final Vec3 ATTACK_OFFSET = new Vec3(0, 0, 2);
    private static final double ATTACK_RADIUS = 2.5F;

    @Override
    public String getMechName() {
        return "pmss03";
    }

    public Pmss03Entity(EntityType<? extends GenericPomkotsMonster> entityType, Level world) {
        super(entityType, world);
    }

    @Override
    public void tick() {
        super.tick();
        if (isAttacking()) {
            this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
        }

        int fuse = this.getFuse();
        if (fuse >= 0) {
            fuse--;
            this.setFuse(fuse);

            if (fuse == 0) {
                explode();
            }
        }
    }

    private static final EntityDataAccessor<Integer> FUSE =
            SynchedEntityData.defineId(Pmss03Entity.class, EntityDataSerializers.INT);

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FUSE, -1); // -1 = 非自爆状態
    }

    public void startSelfDestruct() {
        this.entityData.set(FUSE, 40);
    }

    public void stopSelfDestruct() {
        this.entityData.set(FUSE, -1);
        this.attackingTime = 0;
    }

    public int getFuse() {
        return this.entityData.get(FUSE);
    }

    public void setFuse(int fuse) {
        this.entityData.set(FUSE, fuse);
    }

    public boolean isSelfDestructing() {
        return getFuse() >= 0;
    }

    private void explode() {
        if (!this.level().isClientSide()) {
            Utils.explode(
                    this,
                    this.getX(),
                    this.getY(),
                    this.getZ(),
                    this.getMechData().grenadeExplosionScale,
                    Level.ExplosionInteraction.MOB,
                    this.level()
            );
            this.discard();
        }
    }

    @Override
    protected void startAttack() {
        super.startAttack();
        this.startSelfDestruct();
        this.triggerAnim("shoot_controller", "attack_charge");
    }

    @Override
    protected void tickAttack() {
        super.tickAttack();
    }

    @Override
    public int getMaxAttackCooltime() {
        return 80;
    }

    @Override
    public int getMaxAttackTicks() {
        return 50;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return hurtFromAnySide(source, amount);
    }

    // PORT-NOTE(26.3): hurt() was split into hurtServer/hurtClient. hurtClient gets no amount, so the client copy runs the
    // old hurt() logic with 0 damage (client damage was never applied in 1.20.1 either; only side effects like particles matter).
    @Override
    public boolean hurtClient(DamageSource source) {
        return hurtFromAnySide(source, 0.0F);
    }

    private boolean hurtFromAnySide(DamageSource source, float amount) {
        if (this.isSelfDestructing()) {
            this.stopSelfDestruct();
        }
        return superHurt(source, amount);
    }

    private boolean superHurt(DamageSource source, float amount) {
        return this.level() instanceof ServerLevel serverLevel
                ? super.hurtServer(serverLevel, source, amount)
                : super.hurtClient(source);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.addGoal(1, new MeleeAttackGoal2(this, getMechData().speed, false));
        this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, getMechData().speed));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("basic_move", 0, event -> {
            if (isClosed()) {
                return PlayState.STOP;
            } else if (event.isMoving()) {
                return event.setAndContinue(MonsterAnimations.PMS_WALK);

            } else {
                return event.setAndContinue(MonsterAnimations.PMS_IDLE);

            }
        }).setSoundKeyframeHandler(this::playSounds));

        controllers.add(new AnimationController<>("shoot_controller", state -> PlayState.STOP)
                .triggerableAnim("attack_charge", RawAnimation.begin().thenPlay("animation.pms.attack_charge"))
                .triggerableAnim("close", RawAnimation.begin().thenPlayAndHold("animation.pms.close"))
                .triggerableAnim("open", RawAnimation.begin().thenPlay("animation.pms.boot"))
                .setSoundKeyframeHandler(this::playSounds)
        );
    }

    @Override
    protected void fireOpenAnimation() {
        this.triggerAnim("shoot_controller", "open");
    }

    @Override
    protected void fireCloseAnimation() {
        this.triggerAnim("shoot_controller", "close");
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}

