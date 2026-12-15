package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.KaranEntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.PomkotsCustomAnimations;
import grcmcs.minecraft.mods.pomkotsmechs.entity.npc.pilot.KaranEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class KaranEntityRenderer extends PomkotsGeoEntityRenderer<KaranEntity, LivingEntityRenderState> {
    public KaranEntityRenderer(EntityRendererProvider.Context context) {
        super(context, new KaranEntityModel());
        this.shadowRadius = 0.35F;
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
        PomkotsCustomAnimations.apply(getGeoModel(), renderPassInfo, snapshots);
    }
}
