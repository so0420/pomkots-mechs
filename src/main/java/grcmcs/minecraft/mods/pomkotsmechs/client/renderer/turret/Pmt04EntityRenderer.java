package grcmcs.minecraft.mods.pomkotsmechs.client.renderer.turret;

import com.geckolib.renderer.base.RenderPassInfo;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.turret.Pmt04EntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.PomkotsGeoEntityRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.RenderUtils;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.turret.Pmt04Entity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class Pmt04EntityRenderer extends PomkotsGeoEntityRenderer<Pmt04Entity, LivingEntityRenderState> {
    public Pmt04EntityRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new Pmt04EntityModel());
    }

    @Override
    public void addRenderData(Pmt04Entity entity, Void relatedObject, LivingEntityRenderState renderState, float partialTick) {
        super.addRenderData(entity, relatedObject, renderState, partialTick);
        RenderUtils.putBars(renderState, RenderUtils.captureMobBars(entity, 1.3F));
    }

    @Override
    public void postRenderPass(RenderPassInfo<LivingEntityRenderState> renderPassInfo, SubmitNodeCollector renderTasks) {
        super.postRenderPass(renderPassInfo, renderTasks);
        RenderUtils.submitBars(renderPassInfo, renderTasks);
    }
}
