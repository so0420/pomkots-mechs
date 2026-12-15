package grcmcs.minecraft.mods.pomkotsmechs.mixin;

import grcmcs.minecraft.mods.pomkotsmechs.mission.runtime.MissionManager;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// PORT-NOTE(26.3): replaces Architectury's PlayerEvent.PICKUP_ITEM_POST, which fired in ItemEntity.playerTouch right
// before Player.take, i.e. after the stack was successfully added to the inventory (server side only).
@Mixin(ItemEntity.class)
public abstract class ItemEntityPickupMixin {

    @Inject(
            method = "playerTouch",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/player/Player;take(Lnet/minecraft/world/entity/Entity;I)V"
            )
    )
    private void pomkotsmechs$afterPickup(Player player, CallbackInfo ci) {
        MissionManager.onTrackedItemPickedUp((ItemEntity) (Object) this);
    }
}
