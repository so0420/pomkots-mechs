package grcmcs.minecraft.mods.pomkotsmechs.client.model.projectile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.projectile.SimpleProjectileRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

/** Lightweight crossed-plane reconstruction of the original bulletbeam Geo model. */
public class BeamProjectileModel implements SimpleProjectileRenderer.ProjectileModel {
    private float ageInTicks;

    @Override
    public void setupAnim(float ageInTicks) {
        this.ageInTicks = ageInTicks;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight,
                               int packedOverlay, int color) {
        float cycle = (ageInTicks % 10.0F) / 10.0F;
        float pulse = Mth.sin(cycle * Mth.TWO_PI);

        poseStack.pushPose();
        poseStack.translate(0.0F, 0.0F, -pulse * 0.125F);
        poseStack.scale(1.0F, 1.0F, 1.0F - Math.abs(pulse) * 0.1F);
        poseStack.rotateDegrees(Axis.ZP, 345.0F * cycle);

        for (int i = 0; i < 5; i++) {
            poseStack.pushPose();
            poseStack.rotateDegrees(Axis.ZP, i * 37.5F);
            drawBlade(poseStack.last(), buffer, packedLight, color);
            poseStack.popPose();
        }
        poseStack.popPose();
    }

    private static void drawBlade(PoseStack.Pose pose, VertexConsumer buffer, int light, int color) {
        float halfWidth = 1.5F / 16.0F;
        float front = -24.0F / 16.0F;
        float back = 23.0F / 16.0F;

        // The right/lower streak region in bulletbeam.png, normalized from 128 px.
        float u0 = 0.48F;
        float u1 = 1.0F;
        float v0 = 0.48F;
        float v1 = 0.90F;
        vertex(buffer, pose, -halfWidth, 0.0F, front, u0, v0, light, color);
        vertex(buffer, pose,  halfWidth, 0.0F, front, u0, v1, light, color);
        vertex(buffer, pose,  halfWidth, 0.0F, back,  u1, v1, light, color);
        vertex(buffer, pose, -halfWidth, 0.0F, back,  u1, v0, light, color);
    }

    private static void vertex(VertexConsumer buffer, PoseStack.Pose pose,
                               float x, float y, float z, float u, float v, int light, int color) {
        buffer.addVertex(pose, x, y, z)
                .setColor(color)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }
}
