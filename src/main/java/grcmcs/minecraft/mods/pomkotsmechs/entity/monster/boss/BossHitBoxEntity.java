package grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss;

import net.minecraft.server.level.ServerLevel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.MissileBaseEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.PomkotsThrowableProjectile;
import grcmcs.minecraft.mods.pomkotsmechs.util.Utils;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class BossHitBoxEntity extends LivingEntity {
    private static final EntityDataAccessor<Integer> PARENT_ID = SynchedEntityData.defineId(BossHitBoxEntity.class, EntityDataSerializers.INT);
    protected BaseBossEntity parentEntity;
    protected Consumer<Void> breakCallback;

    public static AttributeSupplier.Builder createMobAttributes() {
        return LivingEntity.createLivingAttributes()
                .add(Attributes.ATTACK_KNOCKBACK)
                .add(Attributes.MAX_HEALTH, 50);
    }

    public BossHitBoxEntity(EntityType<? extends LivingEntity> entityType, Level world) {
        this(entityType, world, null);
    }

    public BossHitBoxEntity(EntityType<? extends LivingEntity> entityType, Level world, BaseBossEntity parent) {
        super(entityType, world);
        this.parentEntity = parent;
        if (parent != null) {
            this.entityData.set(PARENT_ID, parent.getId());
        }
        this.noPhysics = true; // 当たり判定のみで、物理的な挙動はなし
        this.setNoGravity(true);
    }

    public void setBreakCallback(Consumer<Void> breakCallback) {
        this.breakCallback = breakCallback;
    }

    public Vec3 getRelativeParentPos() {
        return Vec3.ZERO;
    }

    public BaseBossEntity getParentEntity() {
        int parentId = this.entityData.get(PARENT_ID);
        if (parentEntity == null || parentEntity.isRemoved() || parentEntity.getId() != parentId) {
            var entity = this.level().getEntity(parentId);
            parentEntity = entity instanceof BaseBossEntity boss ? boss : null;
        }
        return parentEntity;
    }

    public void snapToParent() {
        BaseBossEntity parent = getParentEntity();
        if (parent == null) return;
        Vec3 position = parent.position().add(getRelativeParentPos());
        this.setDeltaMovement(Vec3.ZERO);
        this.setPos(position.x, position.y, position.z);
        this.xo = position.x;
        this.yo = position.y;
        this.zo = position.z;
    }

    public Vec3 getStableAimPosition(boolean aimFoot) {
        BaseBossEntity parent = getParentEntity();
        Vec3 base = parent != null ? parent.position().add(getRelativeParentPos()) : this.position();
        return aimFoot ? base : base.add(0, this.getBbHeight() * 0.5, 0);
    }

    public Vec3 getStableAimVelocity() {
        BaseBossEntity parent = getParentEntity();
        return parent != null ? parent.getDeltaMovement() : Vec3.ZERO;
    }

    @Override
    public void tick() {
        super.tick();

        snapToParent();

        BaseBossEntity parent = getParentEntity();
        if (isParentActive() && parent.getAiMode() == BaseBossEntity.AI_MODE_INACTIVE) {
            return;
        }

        if (!this.level().isClientSide()) {
            // ボスのAABB（現在の位置からの範囲）
            AABB bossBoundingBox = this.getBoundingBox();

            // ボスの近くに存在するProjectileエンティティを取得
            List<PomkotsThrowableProjectile> projectiles = this.level().getEntitiesOfClass(
                    PomkotsThrowableProjectile.class, // Projectileエンティティのクラス
                    bossBoundingBox.inflate(1.0D), // 判定範囲を少し拡大
                    projectile -> !projectile.isRemoved() // 削除されていないエンティティのみ
            );

            List<PomkotsThrowableProjectile> hitProjectiles = new ArrayList<>();
            for (PomkotsThrowableProjectile projectile : projectiles) {
                if (isRelatedShooter(projectile)) {
                    continue;
                }
                if (bossBoundingBox.intersects(projectile.getBoundingBox())) {
                    projectile.onHitEntityPublic(this);
                }
            }
        }

        if (!this.level().isClientSide() && !firstTick && !isParentActive()) {
            this.discard();
        }
    }

    public boolean isRelatedShooter(PomkotsThrowableProjectile projectile) {
        BaseBossEntity parent = getParentEntity();
        return parent != null && parent.equals(projectile.getShooter());
    }

    /** This box covers the boss, so clicks meant for the boss end up here. */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        return isParentActive() ? getParentEntity().interact(player, hand, location) : super.interact(player, hand, location);
    }

    protected boolean isParentActive() {
        BaseBossEntity parent = getParentEntity();
        return parent != null && !parent.isDeadOrDying();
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
        // 当たった場合、親エンティティにダメージを伝える
        if (isParentActive()) {
            BaseBossEntity parent = getParentEntity();
            // FIX(26.3): 1.20.1 invulnerableTime = LivingEntity i-frames, now damageCooldownTime
            parent.damageCooldownTime = 0;
            this.damageCooldownTime = 0;

            return parent.hurtFromAdditionalHitBox(source, amount);

        } else if (Utils.isSystemicDamage(source)) {
            return superHurt(source, amount);
        } else {
            return false;
        }
    }

    private boolean superHurt(DamageSource source, float amount) {
        return this.level() instanceof ServerLevel serverLevel
                ? super.hurtServer(serverLevel, source, amount)
                : super.hurtClient(source);
    }

    public void addStunPoint(int point) {
        if (isParentActive()) {
            getParentEntity().addStunPoint(point);
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PARENT_ID, -1);
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean displayFireAnimation() {
        // 火がついていても表示しない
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
}

