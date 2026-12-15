package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import grcmcs.minecraft.mods.pomkotsmechs.client.model.EarthbreakEntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.EarthbreakEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

public class EarthbreakEntityRenderer extends PomkotsGeoEntityRenderer<EarthbreakEntity, EntityRenderState> {
    public EarthbreakEntityRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new EarthbreakEntityModel());
        // PORT-NOTE(26.3): 4.x assigned this constant scale in preApplyRenderLayers every frame.
        withScale(1.5F, 1.5F);
    }
}
