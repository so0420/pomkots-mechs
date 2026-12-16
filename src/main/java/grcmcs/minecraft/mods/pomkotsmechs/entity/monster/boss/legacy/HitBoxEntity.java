package grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.legacy;

import net.minecraft.server.level.ServerLevel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.PomkotsThrowableProjectile;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class HitBoxEntity extends LivingEntity {
    protected final LivingEntity parentEntity;
    protected Consumer<Void> breakCallback;

    public static AttributeSupplier.Builder createMobAttributes() {
        return LivingEntity.createLivingAttributes()
                .add(Attributes.ATTACK_KNOCKBACK)
                .add(Attributes.MAX_HEALTH, 50);
    }

    public HitBoxEntity(EntityType<? extends LivingEntity> entityType, Level world) {
        this(entityType, world, null);
    }

    public HitBoxEntity(EntityType<? extends LivingEntity> entityType, Level world, LivingEntity parent) {
        super(entityType, world);
        this.parentEntity = parent;
        this.noPhysics = true; // 当たり判定のみで、物理的な挙動はなし
        this.setNoGravity(true);
    }

    public void setBreakCallback(Consumer<Void> breakCallback) {
        this.breakCallback = breakCallback;
    }

    @Override
    public void tick() {
        super.tick();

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
                if (bossBoundingBox.intersects(projectile.getBoundingBox())) {
                    projectile.onHitEntityPublic(this);
                }
            }
        }

        if (this.level() instanceof ServerLevel serverLevel && !firstTick && !isParentActive()) {
            this.kill(serverLevel);
        }
    }

    protected boolean isParentActive() {
        return parentEntity != null && !parentEntity.isDeadOrDying();
    }

    private float damageCount = 39;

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
            if (damageCount < 0) {
                return parentEntity.hurtOrSimulate(source, amount);
            } else {
                if (source.is(DamageTypes.PLAYER_ATTACK)) {
                    damageCount -= amount;

                    if (damageCount < 0 && breakCallback != null) {
                        breakCallback.accept(null);
                    }
                }

                parentEntity.damageCooldownTime = 0; // FIX(26.3): 1.20.1 invulnerableTime = LivingEntity i-frames, now damageCooldownTime
                return parentEntity.hurtOrSimulate(source, amount * 0.5F);
            }

        } else {
            return superHurt(source, amount);
        }
    }

    private boolean superHurt(DamageSource source, float amount) {
        return this.level() instanceof ServerLevel serverLevel
                ? super.hurtServer(serverLevel, source, amount)
                : super.hurtClient(source);
    }
//
//    @Override
//    public boolean isInvisible() {
//        // エンティティを常に不可視に設定
//        return true;
//    }
//
//    @Override
//    public boolean shouldRenderAtSqrDistance(double distance) {
//        // どの距離でも表示しない
//        return false;
//    }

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

