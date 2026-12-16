package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.SlashEntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.SlashEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

public class SlashEntityRenderer extends PomkotsGeoEntityRenderer<SlashEntity, EntityRenderState> {
    public SlashEntityRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new SlashEntityModel());
        withRenderLayer(new PomkotsGlowingGeoLayer<>(this)); // FIX(26.3): 4.x glowmask preprocessing
//        this.scaleHeight = 2.0F;
//        this.scaleWidth = 2.0F;
    }
}
