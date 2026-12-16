package grcmcs.minecraft.mods.pomkotsmechs.entity.monster.mob;

import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;

/**
 * Lightweight, non-physical damage hitbox that follows a small monster by entity id.
 * It performs no projectile scans; vanilla/custom ray hits are forwarded to its parent.
 */
public class SmallMobHitBoxEntity extends Entity {
    private static final EntityDataAccessor<Integer> PARENT_ID = SynchedEntityData.defineId(SmallMobHitBoxEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> HITBOX_WIDTH = SynchedEntityData.defineId(SmallMobHitBoxEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> HITBOX_HEIGHT = SynchedEntityData.defineId(SmallMobHitBoxEntity.class, EntityDataSerializers.FLOAT);

    private BaseSmallMonsterEntity parentMob;

    public SmallMobHitBoxEntity(EntityType<? extends SmallMobHitBoxEntity> entityType, Level level) {
        super(entityType, level);
        noPhysics = true;
        setNoGravity(true);
    }

    @Override
    public void tick() {
        super.tick();

        BaseSmallMonsterEntity parent = getParentMob();
        if (parent == null || parent.isRemoved() || parent.isDeadOrDying()) {
            if (!level().isClientSide()) {
                discard();
            }
            return;
        }

        setOldPosAndRot();
        setPos(parent.getX(), parent.getY(), parent.getZ());
        setYRot(parent.getYRot());
        if (!level().isClientSide() && parent.getDamageHitBox() != this) {
            discard();
        }
    }

    public void attachTo(BaseSmallMonsterEntity parent, float width, float height) {
        parentMob = parent;
        entityData.set(PARENT_ID, parent.getId());
        entityData.set(HITBOX_WIDTH, width);
        entityData.set(HITBOX_HEIGHT, height);
        refreshDimensions();
        setPos(parent.position());
    }

    public BaseSmallMonsterEntity getParentMob() {
        if (parentMob == null || parentMob.isRemoved()) {
            Entity entity = level().getEntity(entityData.get(PARENT_ID));
            parentMob = entity instanceof BaseSmallMonsterEntity parent ? parent : null;
        }
        return parentMob;
    }

    public boolean isAttachedTo(Entity entity) {
        return getParentMob() == entity;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return EntityDimensions.fixed(entityData.get(HITBOX_WIDTH), entityData.get(HITBOX_HEIGHT));
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (HITBOX_WIDTH.equals(key) || HITBOX_HEIGHT.equals(key)) {
            refreshDimensions();
        }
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
        BaseSmallMonsterEntity parent = getParentMob();
        if (parent == null || parent.isDeadOrDying()) {
            return false;
        }

        // FIX(26.3): 1.20.1 invulnerableTime = LivingEntity i-frames, now damageCooldownTime.
        // (The hitbox itself is a plain Entity, where the old field had no effect, so nothing to reset on it.)
        parent.damageCooldownTime = 0;
        return parent.hurtOrSimulate(source, amount);
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean isAttackable() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean displayFireAnimation() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(PARENT_ID, -1);
        builder.define(HITBOX_WIDTH, 0.1F);
        builder.define(HITBOX_HEIGHT, 0.1F);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput compound) {
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput compound) {
    }
}

