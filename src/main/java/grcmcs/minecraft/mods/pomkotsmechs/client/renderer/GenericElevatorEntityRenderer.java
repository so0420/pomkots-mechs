package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import grcmcs.minecraft.mods.pomkotsmechs.client.model.GenericElevatorEntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.misc.GenericElevatorEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public final class GenericElevatorEntityRenderer extends PomkotsGeoEntityRenderer<GenericElevatorEntity, LivingEntityRenderState> {
    public GenericElevatorEntityRenderer(EntityRendererProvider.Context context) {
        super(context, new GenericElevatorEntityModel());
    }

    @Override
    public boolean shouldShowName(GenericElevatorEntity entity, double distToCameraSq) {
        return false;
    }
}
