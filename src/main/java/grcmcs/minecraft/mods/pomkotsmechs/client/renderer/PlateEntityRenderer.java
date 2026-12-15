package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import grcmcs.minecraft.mods.pomkotsmechs.client.model.PlateEntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.PlateEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class PlateEntityRenderer extends PomkotsGeoEntityRenderer<PlateEntity, LivingEntityRenderState> {
    public PlateEntityRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new PlateEntityModel());
        // PORT-NOTE(26.3): 4.x assigned this constant scale in preApplyRenderLayers every frame.
        withScale(1, 1);
    }
}
