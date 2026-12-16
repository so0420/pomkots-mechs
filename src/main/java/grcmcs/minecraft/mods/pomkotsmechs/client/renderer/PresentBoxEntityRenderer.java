package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.PresentBoxEntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.PresentBoxEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class PresentBoxEntityRenderer extends PomkotsGeoEntityRenderer<PresentBoxEntity, LivingEntityRenderState> {
    public PresentBoxEntityRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new PresentBoxEntityModel());
        withRenderLayer(new PomkotsGlowingGeoLayer<>(this)); // FIX(26.3): 4.x glowmask preprocessing
    }
}
