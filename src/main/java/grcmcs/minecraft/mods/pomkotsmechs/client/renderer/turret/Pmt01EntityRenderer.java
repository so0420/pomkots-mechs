package grcmcs.minecraft.mods.pomkotsmechs.client.renderer.turret;

import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.Bones;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.PomkotsGeoTickets;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.turret.Pmt01EntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.PomkotsGeoEntityRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.RenderUtils;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.turret.Pmt01Entity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;

public class Pmt01EntityRenderer extends PomkotsGeoEntityRenderer<Pmt01Entity, LivingEntityRenderState> {
    public Pmt01EntityRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new Pmt01EntityModel());
    }

    @Override
    public void addRenderData(Pmt01Entity entity, Void relatedObject, LivingEntityRenderState renderState, float partialTick) {
        super.addRenderData(entity, relatedObject, renderState, partialTick);
        RenderUtils.putBars(renderState, RenderUtils.captureMobBars(entity, 1.3F));
    }

    // was Pmt01EntityModel.setCustomAnimations
    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);

        var body = snapshots.get("body");
        var main = snapshots.get("main");
        if (body.isPresent() && main.isPresent()) {
            Bones.setRotY(body.get(), renderPassInfo.getGeckolibData(PomkotsGeoTickets.NET_HEAD_YAW) * Mth.DEG_TO_RAD);
            Bones.setRotX(main.get(), renderPassInfo.getGeckolibData(PomkotsGeoTickets.HEAD_PITCH) * Mth.DEG_TO_RAD);
        }
    }

    @Override
    public void postRenderPass(RenderPassInfo<LivingEntityRenderState> renderPassInfo, SubmitNodeCollector renderTasks) {
        super.postRenderPass(renderPassInfo, renderTasks);
        RenderUtils.submitBars(renderPassInfo, renderTasks);
    }
}
