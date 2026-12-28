package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.PolyMeshModels;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;

/** Emissive pass over the glowing polygons of a mesh only (the usual layer would draw the whole mesh a second time). */
public class PolyGlowLayer<T extends GeoAnimatable, O, R extends GeoRenderState> extends PomkotsGlowingGeoLayer<T, O, R> {
    public PolyGlowLayer(GeoRenderer<T, O, R> renderer) {
        super(renderer);
    }

    @Override
    public void submitRenderTask(RenderPassInfo<R> pass, SubmitNodeCollector renderTasks) {
        BakedGeoModel model = pass.model();
        RenderType type = pass.willRender() && !model.isMissingno() ? getRenderType(pass.renderState()) : null;
        // getRenderType stays first: it also prepares the glow and base textures
        if (type == null || !PolyMeshModels.hasGlow(model)) {
            return;
        }
        int light = getBrightness(pass.renderState());
        int overlay = pass.packedOverlay();
        int color = pass.renderColor();
        renderTasks.order(1).submitCustomGeometry(pass.poseStack(), type, (pose, vertices) -> {
            PoseStack poseStack = pass.poseStack();
            poseStack.pushPose();
            poseStack.last().set(pose);
            PolyMeshModels.withGlowOnly(model, () ->
                    pass.renderPosed(() -> model.render(pass, vertices, light, overlay, color)));
            poseStack.popPose();
        });
    }
}
