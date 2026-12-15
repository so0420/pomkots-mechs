package grcmcs.minecraft.mods.pomkotsmechs.mixin;

import grcmcs.minecraft.mods.pomkotsmechs.util.Utils;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.component.SwingAnimation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// PORT-NOTE(26.3): LocalPlayer no longer overrides swing; the swing (animation + packet) is LivingEntity.swing(hand,
// animation, sendToSwingingEntity), so the mixin targets that and only acts on the local player.
@Mixin(LivingEntity.class)
public abstract class LocalPlayerMixin {
//    @Inject(method = "aiStep", at = @At("HEAD"), cancellable = true)
//    private void onUpdateMoveState(CallbackInfo ci) {
//        LocalPlayer player = (LocalPlayer)(Object)this;
//
//        if (player.getMainHandItem().getItem() == PomkotsMechs.CARTON) {
//            // sprintボタンが押されても無効化
//            ((LocalPlayerAccessor) player).setSprintTriggerTime(0);
//        }
//    }

    @Inject(
            method = "swing(Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/item/component/SwingAnimation;Z)Z",
            at = @At("HEAD"),
            cancellable = true
    )
    private void onSwing(InteractionHand hand, SwingAnimation animation, boolean sendToSwingingEntity, CallbackInfoReturnable<Boolean> cir) {
        if (!((Object) this instanceof LocalPlayer player)) {
            return;
        }

        if (Utils.isRidingPomkotsMechs(player)) {
            cir.setReturnValue(false);
        }
    }
}
