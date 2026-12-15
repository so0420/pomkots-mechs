package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.renderer.base.RenderPassInfo;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.DefenseShelterEntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.event.DefenseShelterEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class DefenseShelterEntityRenderer extends PomkotsGeoEntityRenderer<DefenseShelterEntity, LivingEntityRenderState> {
    public DefenseShelterEntityRenderer(EntityRendererProvider.Context context) {
        super(context, new DefenseShelterEntityModel());
        this.shadowRadius = 0.0F;
    }

    @Override
    public boolean shouldShowName(DefenseShelterEntity entity, double distToCameraSq) {
        return false;
    }

    @Override
    public void addRenderData(DefenseShelterEntity entity, Void relatedObject, LivingEntityRenderState renderState, float partialTick) {
        super.addRenderData(entity, relatedObject, renderState, partialTick);
        RenderUtils.putBars(renderState, RenderUtils.captureHealthBar(entity, 2.3F));
    }

    @Override
    public void postRenderPass(RenderPassInfo<LivingEntityRenderState> renderPassInfo, SubmitNodeCollector renderTasks) {
        super.postRenderPass(renderPassInfo, renderTasks);
        RenderUtils.submitBars(renderPassInfo, renderTasks);
    }
}
