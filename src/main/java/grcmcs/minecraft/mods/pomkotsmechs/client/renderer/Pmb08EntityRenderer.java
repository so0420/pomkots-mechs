package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.renderer.base.RenderPassInfo;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.Pmb08EntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.Pmb08Entity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.phys.AABB;

public class Pmb08EntityRenderer extends PomkotsGeoEntityRenderer<Pmb08Entity, LivingEntityRenderState> {
    public Pmb08EntityRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new Pmb08EntityModel());
        // PORT-NOTE(26.3): 4.x assigned this constant scale in preApplyRenderLayers every frame.
        withScale(Pmb08Entity.DEFAULT_SCALE, Pmb08Entity.DEFAULT_SCALE);
    }

    @Override
    public void addRenderData(Pmb08Entity entity, Void relatedObject, LivingEntityRenderState renderState, float partialTick) {
        super.addRenderData(entity, relatedObject, renderState, partialTick);
        RenderUtils.putBars(renderState, RenderUtils.captureBossBars(entity, 6));
    }

    @Override
    public void postRenderPass(RenderPassInfo<LivingEntityRenderState> renderPassInfo, SubmitNodeCollector renderTasks) {
        super.postRenderPass(renderPassInfo, renderTasks);
        RenderUtils.submitBars(renderPassInfo, renderTasks);
    }

    // PORT-NOTE(26.3): Entity#getBoundingBoxForCulling() is now a renderer hook; the boss keeps its own box.
    @Override
    protected AABB getBoundingBoxForCulling(Pmb08Entity entity, float partialTick) {
        return entity.getBoundingBoxForCulling();
    }
}
