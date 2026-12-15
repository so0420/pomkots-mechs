package grcmcs.minecraft.mods.pomkotsmechs.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.cockpit.CockpitHudRendererManager;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.PomkotsVehicleBase;
import grcmcs.minecraft.mods.pomkotsmechs.util.Utils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// PORT-NOTE(26.3): ItemRenderer.render is gone. The first-person item draw (the only ItemDisplayContext.firstPerson() path)
// is ItemStackRenderState.submit inside FirstPersonHandsAndItemsRenderer.submitArmWithItem, so the hook sits right before it.
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class ItemRendererMixin {

    @Inject(
            method = "submitArmWithItem",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"
            )
    )
    private void render(PlayerRenderState playerState, FirstPersonHandsAndItemsRenderState state, float partialTicks, float xRot,
                        InteractionHand hand, float attack, ItemStack itemStack, float inverseArmHeight, PoseStack poseStack,
                        SubmitNodeCollector submitNodeCollector, int light, CallbackInfo ci) {
        Player player = Minecraft.getInstance().player;

        if (player != null && player.getVehicle() instanceof PomkotsVehicleBase vehicle && Utils.shouldRenderCockpit(vehicle)) {
            CameraRenderState camera = Minecraft.getInstance().gameRenderer.gameRenderState().levelRenderState.cameraRenderState;

            // 腕の描画位置を調整
            poseStack.pushPose();

            // そのままだと腕の位置に連動しちゃうので、一回リセット
            poseStack.setIdentity();
            // PORT-NOTE(26.3): see PlayerRendererMixin; 1.20.1 view-space identity is the inverse view rotation here.
            poseStack.mulPose(camera.viewRotationMatrix.invert(new Matrix4f()));

            // 位置とサイズを調整
            poseStack.translate(0.5, -1.8, 0.1);
            poseStack.scale(1, 1f, 1f);

            // 角度を調整（なんもせんとカメラにくっついてきちゃう）
            poseStack.rotateDegrees(Axis.YP, 180);

            poseStack.rotateDegrees(Axis.XP, -player.getXRot()/2);

            // 実描画
            CockpitHudRendererManager.renderCockpit(poseStack, submitNodeCollector, camera, light, vehicle, player);

            poseStack.popPose();
        }
    }
}
