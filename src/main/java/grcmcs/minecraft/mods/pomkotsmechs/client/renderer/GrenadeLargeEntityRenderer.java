package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.constant.DataTickets;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.GrenadeLargeEntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.GrenadeLargeEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.LightCoordsUtil;

public class GrenadeLargeEntityRenderer extends PomkotsGeoEntityRenderer<GrenadeLargeEntity, EntityRenderState> {
    public GrenadeLargeEntityRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new GrenadeLargeEntityModel());
        // PORT-NOTE(26.3): 4.x assigned this constant scale in preApplyRenderLayers every frame.
        withScale(4, 4);
    }

    @Override
    public void addRenderData(GrenadeLargeEntity animatable, Void relatedObject, EntityRenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        // See GrenadeEntityRenderer: keep the projectile bright without using
        // GeckoLib's shared automatic glow-mask cache.
        // PORT-NOTE(26.3): 4.x passed LightTexture.FULL_BRIGHT to actuallyRender; the light now comes from this ticket.
        renderState.addGeckolibData(DataTickets.PACKED_LIGHT, LightCoordsUtil.FULL_BRIGHT);
    }
}
