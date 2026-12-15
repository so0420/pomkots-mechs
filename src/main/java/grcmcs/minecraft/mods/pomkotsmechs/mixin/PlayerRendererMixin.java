package grcmcs.minecraft.mods.pomkotsmechs.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.cockpit.CockpitHudRendererManager;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.PomkotsVehicleBase;
import grcmcs.minecraft.mods.pomkotsmechs.util.Utils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// PORT-NOTE(26.3): PlayerRenderer is now AvatarRenderer and renderRightHand no longer receives the player; the first-person
// hand is always the local player's, so Minecraft.player is used.
@Mixin(AvatarRenderer.class)
public abstract class PlayerRendererMixin {

    @Inject(method = "renderRightHand", at = @At("HEAD"))
    private void onRenderRightHand(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int light, Identifier skinTexture, boolean hasSleeve, CallbackInfo ci) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && player.getVehicle() instanceof PomkotsVehicleBase vehicle && Utils.shouldRenderCockpit(vehicle)) {
            CameraRenderState camera = Minecraft.getInstance().gameRenderer.gameRenderState().levelRenderState.cameraRenderState;

            // 腕の描画位置を調整
            poseStack.pushPose();

            // そのままだと腕の位置に連動しちゃうので、一回リセット
            poseStack.setIdentity();
            // PORT-NOTE(26.3): the hand pass now starts from the inverse view rotation (the model-view stack carries the view
            // rotation), so "identity" in 1.20.1 view space is that inverse here.
            poseStack.mulPose(camera.viewRotationMatrix.invert(new Matrix4f()));

            // 位置とサイズを調整
            poseStack.translate(0.5, -1.8, 0.1);
            poseStack.scale(1, 1f, 1f);

            // 角度を調整（なんもせんとカメラにくっついてきちゃう）
            poseStack.rotateDegrees(Axis.YP, 180);
            poseStack.rotateDegrees(Axis.XP, -player.getXRot() / 2);

            // 実描画
            CockpitHudRendererManager.renderCockpit(poseStack, submitNodeCollector, camera, light, vehicle, player);

            poseStack.popPose();
        }
    }
}
