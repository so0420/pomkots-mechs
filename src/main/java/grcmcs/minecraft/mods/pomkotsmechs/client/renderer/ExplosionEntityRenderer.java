package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import grcmcs.minecraft.mods.pomkotsmechs.client.model.ExplosionEntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.ExplosionEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

public class ExplosionEntityRenderer extends PomkotsGeoEntityRenderer<ExplosionEntity, EntityRenderState> {
    public ExplosionEntityRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new ExplosionEntityModel());
//        addRenderLayer(new AutoGlowingGeoLayer<>(this));
        // PORT-NOTE(26.3): 4.x assigned this constant scale in preApplyRenderLayers every frame.
        withScale(2.0F, 2.0F);
    }
}
