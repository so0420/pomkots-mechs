package grcmcs.minecraft.mods.pomkotsmechs.items;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.port.ItemNbt;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.Pmv01Entity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.Pmv02Entity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.Pmv03Entity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class CoreStonePMV03Item extends Item {
    // 使用済みフラグのキー
    private static final String USED_KEY = PomkotsMechs.MODID + ":corestone:used";

    public CoreStonePMV03Item(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level world, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        CompoundTag nbt = ItemNbt.get(stack);

        // 1回目の使用：ロボット召喚
        if (!nbt.getBooleanOr(USED_KEY, false)) {
            if (!world.isClientSide()) { // サーバー側のみで実行
                summonRobot(world, player);
            }
            ItemNbt.edit(stack, t -> t.putBoolean(USED_KEY, true)); // 使用済みに設定
            return InteractionResult.SUCCESS;
        } else {
            return InteractionResult.FAIL; // ロボットがいない場合は失敗
        }
    }

    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (target instanceof Pmv03Entity robot) {
            // ロボットの体力を回復
            robot.heal(20.0F);
            robot.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 1, 3)); // 回復エフェクト

            return;
        }
        super.hurtEnemy(stack, target, attacker);
    }
    // ロボットを召喚するメソッド
    private void summonRobot(Level world, Player player) {
        Pmv03Entity robot = createInstance(world);
        robot.snapTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
        world.addFreshEntity(robot);
    }

    protected Pmv03Entity createInstance(Level world) {
        return new Pmv03Entity(PomkotsMechs.PMV03.get(), world);
    }
}
