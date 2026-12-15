package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.RenderPassInfo;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.EarthraiseEntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.EarthraiseEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

public class EarthraiseEntityRenderer extends PomkotsGeoEntityRenderer<EarthraiseEntity, EntityRenderState> {
    /** PORT-NOTE(26.3): 4.x assigned the shared renderer scale from the entity in preApplyRenderLayers (applied from the next render); the scale is now per entity. */
    private static final DataTicket<Float> SCALE_WIDTH = DataTicket.create("pomkotsmechs_earthraise_scale_width", Float.class);
    private static final DataTicket<Float> SCALE_HEIGHT = DataTicket.create("pomkotsmechs_earthraise_scale_height", Float.class);

    public EarthraiseEntityRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new EarthraiseEntityModel());
    }

    @Override
    public void addRenderData(EarthraiseEntity animatable, Void relatedObject, EntityRenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        renderState.addGeckolibData(SCALE_HEIGHT, animatable.getScaleHeight());
        renderState.addGeckolibData(SCALE_WIDTH, animatable.getScaleWidth());
    }

    @Override
    public void scaleModelForRender(RenderPassInfo<EntityRenderState> renderPassInfo, float widthScale, float heightScale) {
        super.scaleModelForRender(renderPassInfo,
                widthScale * renderPassInfo.getOrDefaultGeckolibData(SCALE_WIDTH, 1f),
                heightScale * renderPassInfo.getOrDefaultGeckolibData(SCALE_HEIGHT, 1f));
    }
}
