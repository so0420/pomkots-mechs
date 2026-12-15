package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.Pmss03EntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.PomkotsCustomAnimations;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.mob.tiny.Pmss03Entity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

public class Pmss03EntityRenderer extends PomkotsGeoEntityRenderer<Pmss03Entity, LivingEntityRenderState> {
    public Pmss03EntityRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new Pmss03EntityModel());
    }

    @Override
    public void addRenderData(Pmss03Entity entity, Void relatedObject, LivingEntityRenderState renderState, float partialTick) {
        super.addRenderData(entity, relatedObject, renderState, partialTick);
        RenderUtils.putBars(renderState, RenderUtils.captureMobBars(entity, 1));
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
        PomkotsCustomAnimations.apply(getGeoModel(), renderPassInfo, snapshots);
    }

    @Override
    public void postRenderPass(RenderPassInfo<LivingEntityRenderState> renderPassInfo, SubmitNodeCollector renderTasks) {
        super.postRenderPass(renderPassInfo, renderTasks);
        RenderUtils.submitBars(renderPassInfo, renderTasks);
    }

    @Override
    public int getPackedOverlay(Pmss03Entity entity, Void relatedObject, float u, float partialTick) {
        if (!entity.isSelfDestructing()) {
            return super.getPackedOverlay(entity, relatedObject, u, partialTick);
        }

        float fuse = entity.getFuse() - partialTick;

        // 点滅周期
        if ((int)(fuse / 5) % 2 == 0) {
            return OverlayTexture.pack(OverlayTexture.u(1.0F), 10);
        }

        return OverlayTexture.NO_OVERLAY;
    }
}
