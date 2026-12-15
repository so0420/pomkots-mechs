package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import grcmcs.minecraft.mods.pomkotsmechs.client.model.MiddleElevatorEntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.misc.MiddleElevatorEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public final class MiddleElevatorEntityRenderer extends PomkotsGeoEntityRenderer<MiddleElevatorEntity, LivingEntityRenderState> {
    public MiddleElevatorEntityRenderer(EntityRendererProvider.Context context) {
        super(context, new MiddleElevatorEntityModel());
    }

    @Override
    public boolean shouldShowName(MiddleElevatorEntity entity, double distToCameraSq) {
        return false;
    }
}
