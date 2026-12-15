package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.Pmvt01EntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.PomkotsCustomAnimations;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.turret.Pmvt01Entity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class Pmvt01EntityRenderer extends PomkotsGeoEntityRenderer<Pmvt01Entity, LivingEntityRenderState> {
    public Pmvt01EntityRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new Pmvt01EntityModel());
    }

    @Override
    public void addRenderData(Pmvt01Entity animatable, Void relatedObject, LivingEntityRenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        RenderUtils.putBars(renderState, RenderUtils.captureAdditionalHud(animatable));
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
        PomkotsCustomAnimations.apply(getGeoModel(), renderPassInfo, snapshots);
    }

    @Override
    public void postRenderPass(RenderPassInfo<LivingEntityRenderState> renderPassInfo, SubmitNodeCollector renderTasks) {
        super.postRenderPass(renderPassInfo, renderTasks);
        // PORT-NOTE(26.3): 4.x drew this HUD at the end of actuallyRender (inside the model scale).
        RenderUtils.submitBarsScaled(renderPassInfo, renderTasks, this.scaleWidth, this.scaleHeight);
    }

    // PORT-NOTE(26.3): Entity.noCulling was removed; this vehicle was never culled in 1.20.1.
    @Override
    protected boolean affectedByCulling(Pmvt01Entity entity) {
        return false;
    }
}
