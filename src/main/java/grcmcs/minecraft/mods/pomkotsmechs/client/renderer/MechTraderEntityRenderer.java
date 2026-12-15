package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.MechTraderEntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.PomkotsCustomAnimations;
import grcmcs.minecraft.mods.pomkotsmechs.entity.npc.trader.MechTraderEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class MechTraderEntityRenderer extends PomkotsGeoEntityRenderer<MechTraderEntity, LivingEntityRenderState> {
    public MechTraderEntityRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new MechTraderEntityModel());
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
        PomkotsCustomAnimations.apply(getGeoModel(), renderPassInfo, snapshots);
    }
}
