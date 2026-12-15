package grcmcs.minecraft.mods.pomkotsmechs.mixin;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class PlayerMixin extends LivingEntity {
    @Shadow public abstract Inventory getInventory();

    protected PlayerMixin(EntityType<? extends LivingEntity> entityType, Level world) {
        super(entityType, world);
    }

    @Inject(method = "dropEquipment", cancellable = true, at = @At("HEAD"))
    private void onDropEquipment(ServerLevel level, CallbackInfo ci) {
        super.dropEquipment(level);

        if (!level.getGameRules().get(GameRules.KEEP_INVENTORY)) {
            var inv = getInventory();
            this.destroyVanishingCursedItems(inv);

            // PORT-NOTE(26.3): Inventory.items/armor/offhand are no longer public lists; armor and offhand live in the
            // entity equipment. Walking every inventory slot covers main + armor + offhand (body/saddle are always empty
            // for players), and createItemStackToDrop(randomly) + addFreshEntity is the old drop(stack, true, false).
            for (int i = 0; i < inv.getContainerSize(); i++) {
                ItemStack itemStack = inv.getItem(i);
                if (!itemStack.isEmpty() && isDropTarget(itemStack)) {
                    ItemEntity drop = inv.player.createItemStackToDrop(itemStack, true, false);
                    if (drop != null) {
                        level.addFreshEntity(drop);
                    }
                    inv.setItem(i, ItemStack.EMPTY);
                }
            }
        }

        ci.cancel();
    }

    protected boolean isDropTarget(ItemStack stack) {
        return !stack.is(PomkotsMechs.KEYCARD_ITEM.get()) && !stack.is(PomkotsMechs.POMKOTS_RADAR_ITEM.get());
    }

    protected void destroyVanishingCursedItems(Inventory inventory) {
        for(int i = 0; i < inventory.getContainerSize(); ++i) {
            ItemStack itemStack = inventory.getItem(i);
            if (!itemStack.isEmpty() && EnchantmentHelper.has(itemStack, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP)) {
                inventory.removeItemNoUpdate(i);
            }
        }
    }
}
