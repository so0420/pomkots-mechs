package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.renderer.base.RenderPassInfo;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.TransportShipEntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.event.TransportShipEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class TransportShipEntityRenderer extends PomkotsGeoEntityRenderer<TransportShipEntity, LivingEntityRenderState> {
    public TransportShipEntityRenderer(EntityRendererProvider.Context context) {
        super(context, new TransportShipEntityModel());
        this.shadowRadius = 0.0F;
    }

    @Override
    public boolean shouldShowName(TransportShipEntity entity, double distToCameraSq) {
        return false;
    }

    @Override
    public void addRenderData(TransportShipEntity entity, Void relatedObject, LivingEntityRenderState renderState, float partialTick) {
        super.addRenderData(entity, relatedObject, renderState, partialTick);
        RenderUtils.putBars(renderState, RenderUtils.captureHealthBar(entity, 2.3F));
    }

    @Override
    public void postRenderPass(RenderPassInfo<LivingEntityRenderState> renderPassInfo, SubmitNodeCollector renderTasks) {
        super.postRenderPass(renderPassInfo, renderTasks);
        RenderUtils.submitBars(renderPassInfo, renderTasks);
    }
}
