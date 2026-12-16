package grcmcs.minecraft.mods.pomkotsmechs.entity.projectile;

import grcmcs.minecraft.mods.pomkotsmechs.entity.PomkotsNoCulling;
import net.minecraft.network.syncher.SynchedEntityData;
import grcmcs.minecraft.mods.pomkotsmechs.client.particles.ParticleUtil;
import grcmcs.minecraft.mods.pomkotsmechs.config.BattleBalance;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.custom.PomkotsCustomThrowableProjectile;
import grcmcs.minecraft.mods.pomkotsmechs.util.Utils;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;

public class NeedleEntity extends PomkotsCustomThrowableProjectile implements GeoEntity, GeoAnimatable, PomkotsNoCulling {
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private static final int MAX_LIFE_TICKS = 60;
    private int lifeTicks = 0;
    private float damage;
    private LivingEntity shooter = null;
    private int stopTicks = 0;

    public void setExplosionScale(float explosionScale) {
        this.explosionScale = explosionScale;
    }

    private float explosionScale = 5;

    public NeedleEntity(EntityType<? extends ThrowableProjectile> entityType, Level level) {
        this(entityType, level, null);
    }

    public NeedleEntity(EntityType<? extends ThrowableProjectile> entityType, Level level, LivingEntity shooter) {
        this(entityType, level, shooter, BattleBalance.MECH_RIFLE_DAMAGE);
    }

    public NeedleEntity(EntityType<? extends ThrowableProjectile> entityType, Level world, LivingEntity shooter, float damage) {
        super(entityType, world, shooter,MAX_LIFE_TICKS, damage, 0);
        this.setNoGravity(true);
        this.noPhysics = true;
        this.shooter = shooter;
        this.damage = damage;
    }

    @Override
    public boolean shouldRender(double a, double b, double c) {
        return true;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double e) {
        return true;
    }

    @Override
    public void tick() {
        if (stopTicks < 1) {
            // 弾速が早すぎると、ティック間にすり抜けちゃうのでレイキャスティングで補完
            var hitResult = ProjectileUtil.raycastBoundingCheck(this);
            if (hitResult.getType() != HitResult.Type.MISS) {
                this.onHit(hitResult);
            }

            super.tick();
            this.needsSync = true;

        } else {
            this.setDeltaMovement(0,0,0);
            stopTicks++;
            if (stopTicks > 20) {
                createExplosion(this.position());
                this.discard();
            }
        }

        if(this.lifeTicks++ >= MAX_LIFE_TICKS) {
            this.discard();
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult entityHitResult) {
        handleEntityHit(entityHitResult.getEntity());
    }

    public void handleEntityHit(Entity entity) {
        if (entity.equals(shooter) || entity instanceof NeedleEntity) {
            return;
        }

        entity.hurtOrSimulate(entity.damageSources().thrown(this, this.getOwner() != null ? this.getOwner() : this), damage);
        if (entity instanceof LivingEntity livingHit) livingHit.damageCooldownTime = 0; // FIX(26.3): 1.20.1 invulnerableTime = LivingEntity i-frames, now damageCooldownTime

        this.discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult blockHitResult) {
        this.stopTicks = 1;
        this.setDeltaMovement(0,0,0);
    }

    private void createExplosion(Vec3 pos) {
        Level world = level();
        if (!world.isClientSide()) {
            if (ProjectileUtil.isDestructionAllowed(this)) {
                Utils.explode(this,  pos.x, pos.y + 2, pos.z, explosionScale, false, Level.ExplosionInteraction.BLOCK, this.level());

            } else {
                Utils.explode(this,  pos.x, pos.y + 2, pos.z, explosionScale, false, Level.ExplosionInteraction.NONE, this.level());
            }
        }
    }

    @Override
    public void onClientRemoval() {
        if (this.level().isClientSide()) {
            ParticleUtil.addSparkParticles(this.position(), this.level());
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        // PORT-NOTE(26.3): synched data is array-backed; every subclass must define the parent's prediction ids
        defineLinearPredictionData(builder);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("rotation", 0, event -> {
            return event.setAndContinue(RawAnimation.begin().thenPlayAndHold("animation.missile.idle"));
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

}
