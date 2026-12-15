package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.Pmc01EntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.carrier.Pmc01Entity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class Pmc01EntityRenderer extends PomkotsGeoEntityRenderer<Pmc01Entity, LivingEntityRenderState> {
    public Pmc01EntityRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new Pmc01EntityModel());
    }

    @Override
    public void addRenderData(Pmc01Entity animatable, Void relatedObject, LivingEntityRenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        RenderUtils.putBars(renderState, RenderUtils.captureAdditionalHud(animatable));
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
//        model.getBone("root").get().setRotY((float)Math.toRadians(animatable.getYRot()));
    }

    @Override
    public void postRenderPass(RenderPassInfo<LivingEntityRenderState> renderPassInfo, SubmitNodeCollector renderTasks) {
        super.postRenderPass(renderPassInfo, renderTasks);
        // PORT-NOTE(26.3): 4.x drew this HUD at the end of actuallyRender (inside the model scale).
        RenderUtils.submitBarsScaled(renderPassInfo, renderTasks, this.scaleWidth, this.scaleHeight);
    }
}
