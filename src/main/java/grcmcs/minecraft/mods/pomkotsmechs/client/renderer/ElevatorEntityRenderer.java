package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.renderer.base.RenderPassInfo;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.ElevetorEntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.misc.ElevatorEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class ElevatorEntityRenderer extends PomkotsGeoEntityRenderer<ElevatorEntity, LivingEntityRenderState> {
    public ElevatorEntityRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new ElevetorEntityModel());
    }

    @Override
    public void addRenderData(ElevatorEntity entity, Void relatedObject, LivingEntityRenderState renderState, float partialTick) {
        super.addRenderData(entity, relatedObject, renderState, partialTick);
        if (entity.getMode() == ElevatorEntity.Mode.WAITING
                && entity.getPassengers().isEmpty()) {
            var mc = Minecraft.getInstance();
            if (mc.player != null && mc.player.getUUID().equals(entity.getPassengerUUID())) {
                RenderUtils.putBars(renderState, RenderUtils.captureMarking(entity, 1.3F));
            }
        }
    }

    @Override
    public void postRenderPass(RenderPassInfo<LivingEntityRenderState> renderPassInfo, SubmitNodeCollector renderTasks) {
        super.postRenderPass(renderPassInfo, renderTasks);
        RenderUtils.submitBars(renderPassInfo, renderTasks);
    }

    @Override
    public boolean shouldShowName(ElevatorEntity entity, double distToCameraSq) {
        return false;
    }
}
