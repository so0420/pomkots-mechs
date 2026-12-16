package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.KujiraEntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.KujiraEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class KujiraEntityRenderer extends PomkotsGeoEntityRenderer<KujiraEntity, LivingEntityRenderState> {
    public KujiraEntityRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new KujiraEntityModel());
        withRenderLayer(new PomkotsGlowingGeoLayer<>(this)); // FIX(26.3): 4.x glowmask preprocessing
        // PORT-NOTE(26.3): 4.x assigned this constant scale in preApplyRenderLayers every frame.
        withScale(2.0F, 2.0F);
//        model.getBone("bone").get().setRotY((float)Math.toRadians(animatable.getYRot()));
    }
}
