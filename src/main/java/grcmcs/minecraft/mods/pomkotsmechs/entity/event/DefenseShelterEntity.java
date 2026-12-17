package grcmcs.minecraft.mods.pomkotsmechs.entity.event;

import grcmcs.minecraft.mods.pomkotsmechs.util.LegacyBlockEffects;

import grcmcs.minecraft.mods.pomkotsmechs.entity.PomkotsNoCulling;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animation.AnimationController;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;

/**
 * Large stationary shelter used to physically block a base entrance.
 *
 * EntityDimensions only supports a square horizontal footprint, so this entity
 * supplies its own yaw-aware 10 x 11 x 2 bounding box.
 */
public class DefenseShelterEntity extends LivingEntity implements GeoEntity, PomkotsNoCulling {
    public static final float SHELTER_WIDTH = 10.0F;
    public static final float SHELTER_HEIGHT = 11.0F;
    public static final float SHELTER_DEPTH = 2.0F;

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    public DefenseShelterEntity(EntityType<? extends LivingEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createMobAttributes() {
        return LivingEntity.createLivingAttributes()
                .add(Attributes.MAX_HEALTH, 256.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.ARMOR, 18);
    }

    @Override
    public void tick() {
        float fixedYaw = getYRot();
        setNoGravity(true);
        setDeltaMovement(Vec3.ZERO);
        super.tick();
        lockRotation(fixedYaw);
        setDeltaMovement(Vec3.ZERO);
        setBoundingBox(makeBoundingBox());
    }

    /**
     * LivingEntity normally lets its body rotation follow its entity rotation
     * gradually. This entity is a stationary structure, so that interpolation
     * makes a shelter spawned at 90 degrees appear to stop at an intermediate
     * angle. Keep every rotation value aligned with the configured spawn yaw.
     */
    private void lockRotation(float yaw) {
        setYRot(yaw);
        yRotO = yaw;
        yBodyRot = yaw;
        yBodyRotO = yaw;
        yHeadRot = yaw;
        yHeadRotO = yaw;
    }

    @Override
    protected AABB makeBoundingBox(Vec3 position) {
        double radians = Math.toRadians(getYRot());
        double absCos = Math.abs(Math.cos(radians));
        double absSin = Math.abs(Math.sin(radians));
        double halfX = (SHELTER_WIDTH * absCos + SHELTER_DEPTH * absSin) * 0.5D;
        double halfZ = (SHELTER_WIDTH * absSin + SHELTER_DEPTH * absCos) * 0.5D;

        return new AABB(
                position.x - halfX,
                position.y,
                position.z - halfZ,
                position.x + halfX,
                position.y + SHELTER_HEIGHT,
                position.z + halfZ
        );
    }

    @Override
    public void move(MoverType type, Vec3 movement) {
        // This is a fixed defensive structure, not a movable mob.
    }

    @Override
    public void push(Entity entity) {
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith(Entity other) {
        return true;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE_ENTITY;
    }

    @Override
    public boolean isInWall() {
        return false;
    }

    // PORT-NOTE(26.3): checkInsideBlocks() was replaced by movement-based block effects; disable them the same way.
    @Override
    protected boolean isAffectedByBlocks() {
        return false;
    }

    // FIX(26.3): re-apply the lava / water (and stepOn / rain) handling that 1.20.1 kept with an empty checkInsideBlocks().
    @Override
    protected void applyEffectsFromBlocks() {
        super.applyEffectsFromBlocks();
        LegacyBlockEffects.apply(this, false, this::playEntityOnFireExtinguishedSound, this::getFireImmuneTicks);
    }

    @Override
    public boolean isAffectedByFluids() {
        return false;
    }

    @Override
    public int decreaseAirSupply(int air) {
        return air;
    }

    @Override
    public boolean displayFireAnimation() {
        return false;
    }

    @Override
    public void die(DamageSource damageSource) {
        if (!this.dead && !level().isClientSide()) {
            triggerAnim("action_controller", "break");
        }
        super.die(damageSource);
    }


    @Override
    public ItemStack getItemBySlot(EquipmentSlot slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public void setItemSlot(EquipmentSlot slot, ItemStack stack) {
    }

    @Override
    public HumanoidArm getMainArm() {
        return HumanoidArm.RIGHT;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(
                new AnimationController<DefenseShelterEntity>("action_controller",
                        state -> PlayState.STOP
                ).triggerableAnim(
                        "break",
                        RawAnimation.begin().thenPlayAndHold("animation.bossbox.break")
                )
        );
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}
