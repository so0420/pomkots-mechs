package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.PolyMeshModels;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.HumanoidBossModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.HumanoidBossEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.phys.AABB;

public class HumanoidBossRenderer<T extends HumanoidBossEntity> extends PomkotsGeoEntityRenderer<T, LivingEntityRenderState> {
    public HumanoidBossRenderer(EntityRendererProvider.Context context, String name) {
        super(context, new HumanoidBossModel<>(name));
        withRenderLayer(new GlowLayer<>(this));
    }

    @Override
    public void addRenderData(T entity, Void relatedObject, LivingEntityRenderState renderState, float partialTick) {
        super.addRenderData(entity, relatedObject, renderState, partialTick);
        RenderUtils.putBars(renderState, RenderUtils.captureBossBars(entity, 7));
    }

    @Override
    public void postRenderPass(RenderPassInfo<LivingEntityRenderState> renderPassInfo, SubmitNodeCollector renderTasks) {
        super.postRenderPass(renderPassInfo, renderTasks);
        RenderUtils.submitBars(renderPassInfo, renderTasks);
    }

    /** The death animation takes the place of the vanilla sideways fall. */
    @Override
    protected float getDeathMaxRotation(GeoRenderState renderState) {
        return 0;
    }

    @Override
    protected AABB getBoundingBoxForCulling(T entity, float partialTick) {
        return entity.getBoundingBoxForCulling();
    }

    /** Emissive pass over the glowing polygons only (the usual layer would draw the whole mesh a second time). */
    private static class GlowLayer<T extends HumanoidBossEntity> extends PomkotsGlowingGeoLayer<T, Void, LivingEntityRenderState> {
        GlowLayer(GeoRenderer<T, Void, LivingEntityRenderState> renderer) {
            super(renderer);
        }

        @Override
        public void submitRenderTask(RenderPassInfo<LivingEntityRenderState> pass, SubmitNodeCollector renderTasks) {
            BakedGeoModel model = pass.model();
            RenderType type = pass.willRender() && !model.isMissingno() ? getRenderType(pass.renderState()) : null;
            if (type == null) {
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
}
