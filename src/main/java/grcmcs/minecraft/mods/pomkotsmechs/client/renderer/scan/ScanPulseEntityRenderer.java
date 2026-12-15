package grcmcs.minecraft.mods.pomkotsmechs.client.renderer.scan;

import com.mojang.blaze3d.vertex.PoseStack;
import grcmcs.minecraft.mods.pomkotsmechs.misc.scan.ScanPulseEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

public class ScanPulseEntityRenderer
        extends EntityRenderer<ScanPulseEntity, ScanPulseEntityRenderer.State> {

    public ScanPulseEntityRenderer(
            EntityRendererProvider.Context context
    ) {
        super(context);
    }

    public static class State extends EntityRenderState {
        public boolean visible;
        public float radius;
        public float maxRadius;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(
            ScanPulseEntity pulse,
            State state,
            float partialTick
    ) {
        super.extractRenderState(pulse, state, partialTick);

        Player localPlayer = Minecraft.getInstance().player;

        state.visible = localPlayer != null
                && pulse.isVisibleTo(localPlayer);
        state.radius = pulse.getRadius(partialTick);
        state.maxRadius = pulse.getMaxRadius();
    }

    @Override
    public void submit(
            State state,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            CameraRenderState camera
    ) {
        if (!state.visible) {
            return;
        }

        float radius = state.radius;
        float maxRadius = state.maxRadius;

        /*
         * 最大半径の80%を超えたらフェードアウト開始。
         *
         * radius == maxRadius * 0.8 → alphaMultiplier = 1
         * radius == maxRadius       → alphaMultiplier = 0
         */
        float fadeStartRadius = maxRadius * 0.8F;

        float alphaMultiplier;

        if (radius <= fadeStartRadius) {
            alphaMultiplier = 1.0F;
        } else {
            alphaMultiplier = 1.0F - Mth.clamp(
                    (radius - fadeStartRadius)
                            / (maxRadius - fadeStartRadius),
                    0.0F,
                    1.0F
            );
        }

        ScanDomeRenderer.render(
                poseStack,
                collector,
                radius,
                alphaMultiplier
        );

        super.submit(
                state,
                poseStack,
                collector,
                camera
        );
    }

    @Override
    public boolean shouldRender(
            ScanPulseEntity pulse,
            Frustum frustum,
            double cameraX,
            double cameraY,
            double cameraZ,
            float partialTicks
    ) {
        Player localPlayer = Minecraft.getInstance().player;

        if (localPlayer == null
                || !pulse.isVisibleTo(localPlayer)) {
            return false;
        }

        double radius = pulse.getMaxRadius();

        AABB domeBox = new AABB(
                pulse.getX() - radius,
                pulse.getY() - radius,
                pulse.getZ() - radius,
                pulse.getX() + radius,
                pulse.getY() + radius,
                pulse.getZ() + radius
        );

        return frustum.isVisible(domeBox);
    }
}
