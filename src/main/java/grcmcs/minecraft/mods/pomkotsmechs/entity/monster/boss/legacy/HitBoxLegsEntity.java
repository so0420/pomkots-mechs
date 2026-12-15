package grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.legacy;

import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class HitBoxLegsEntity extends HitBoxEntity {
    public static AttributeSupplier.Builder createMobAttributes() {
        return createLivingAttributes()
                .add(Attributes.ATTACK_KNOCKBACK)
                .add(Attributes.MAX_HEALTH, 50);
    }

    public HitBoxLegsEntity(EntityType<? extends LivingEntity> entityType, Level world) {
        this(entityType, world, null);
    }

    public HitBoxLegsEntity(EntityType<? extends LivingEntity> entityType, Level world, LivingEntity parent) {
        super(entityType, world, parent);
    }

    private float damageCount = 100;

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
            damageCount -= amount;

            if (damageCount < 0 && breakCallback != null) {
                breakCallback.accept(null);
                damageCount = 100;
            }

            return parentEntity.hurtOrSimulate(source, amount * 0.5F);
        } else {
            return superHurt(source, amount);
        }
    }

    private boolean superHurt(DamageSource source, float amount) {
        return this.level() instanceof ServerLevel serverLevel
                ? super.hurtServer(serverLevel, source, amount)
                : super.hurtClient(source);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (isParentActive()) {
            return parentEntity.interact(player, hand, location);
        } else {
            return super.interact(player, hand, location);
        }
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
}

