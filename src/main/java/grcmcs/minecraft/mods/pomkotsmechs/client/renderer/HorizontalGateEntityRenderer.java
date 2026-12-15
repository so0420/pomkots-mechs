package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import grcmcs.minecraft.mods.pomkotsmechs.client.model.HorizontalGateEntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.misc.HorizontalGateEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public final class HorizontalGateEntityRenderer extends PomkotsGeoEntityRenderer<HorizontalGateEntity, LivingEntityRenderState> {
    public HorizontalGateEntityRenderer(EntityRendererProvider.Context context) {
        super(context, new HorizontalGateEntityModel());
    }

    @Override
    public boolean shouldShowName(HorizontalGateEntity entity, double distToCameraSq) {
        return false;
    }
}
