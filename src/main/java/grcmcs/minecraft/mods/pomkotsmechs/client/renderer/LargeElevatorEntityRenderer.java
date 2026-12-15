package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import grcmcs.minecraft.mods.pomkotsmechs.client.model.LargeElevatorEntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.misc.LargeElevatorEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public final class LargeElevatorEntityRenderer extends PomkotsGeoEntityRenderer<LargeElevatorEntity, LivingEntityRenderState> {
    public LargeElevatorEntityRenderer(EntityRendererProvider.Context context) {
        super(context, new LargeElevatorEntityModel());
    }

    @Override
    public boolean shouldShowName(LargeElevatorEntity entity, double distToCameraSq) {
        return false;
    }
}
