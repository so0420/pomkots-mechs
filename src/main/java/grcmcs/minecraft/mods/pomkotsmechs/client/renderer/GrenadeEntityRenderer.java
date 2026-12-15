package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.constant.DataTickets;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.GrenadeEntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.GrenadeEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.LightCoordsUtil;

public class GrenadeEntityRenderer extends PomkotsGeoEntityRenderer<GrenadeEntity, EntityRenderState> {
    public GrenadeEntityRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new GrenadeEntityModel());
        // PORT-NOTE(26.3): 4.x assigned this constant scale in preApplyRenderLayers every frame.
        withScale(2, 2);
    }

    @Override
    public void addRenderData(GrenadeEntity animatable, Void relatedObject, EntityRenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        // Do not use AutoGlowingGeoLayer here. Its glow-mask lookup shares the
        // grenade base texture with the lightweight projectile renderer and can
        // poison GeckoLib's texture/render-type cache on Forge.
        // PORT-NOTE(26.3): 4.x passed LightTexture.FULL_BRIGHT to actuallyRender; the light now comes from this ticket.
        renderState.addGeckolibData(DataTickets.PACKED_LIGHT, LightCoordsUtil.FULL_BRIGHT);
    }
}
