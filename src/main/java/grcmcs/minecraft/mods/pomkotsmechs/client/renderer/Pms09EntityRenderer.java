package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.renderer.base.RenderPassInfo;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.Pms09EntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.mob.Pms09Entity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class Pms09EntityRenderer extends PomkotsGeoEntityRenderer<Pms09Entity, LivingEntityRenderState> {
    public Pms09EntityRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new Pms09EntityModel());
    }

    @Override
    public void addRenderData(Pms09Entity entity, Void relatedObject, LivingEntityRenderState renderState, float partialTick) {
        super.addRenderData(entity, relatedObject, renderState, partialTick);
        RenderUtils.putBars(renderState, RenderUtils.captureMobBars(entity, 1.3F));
    }

    @Override
    public void postRenderPass(RenderPassInfo<LivingEntityRenderState> renderPassInfo, SubmitNodeCollector renderTasks) {
        super.postRenderPass(renderPassInfo, renderTasks);
        RenderUtils.submitBars(renderPassInfo, renderTasks);
    }
}
