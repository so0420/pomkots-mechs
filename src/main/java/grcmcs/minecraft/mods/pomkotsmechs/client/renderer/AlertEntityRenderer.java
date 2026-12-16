package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.AlertEntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.custom.AlertEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

public class AlertEntityRenderer extends PomkotsGeoEntityRenderer<AlertEntity, EntityRenderState> {
    public AlertEntityRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new AlertEntityModel());
        withRenderLayer(new PomkotsGlowingGeoLayer<>(this)); // FIX(26.3): 4.x glowmask preprocessing
    }
}
