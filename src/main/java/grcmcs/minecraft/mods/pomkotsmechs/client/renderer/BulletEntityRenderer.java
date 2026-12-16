package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.BulletEntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.BulletEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

public class BulletEntityRenderer extends PomkotsGeoEntityRenderer<BulletEntity, EntityRenderState> {
    public BulletEntityRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new BulletEntityModel());
        withRenderLayer(new PomkotsGlowingGeoLayer<>(this)); // FIX(26.3): 4.x glowmask preprocessing
    }
}
