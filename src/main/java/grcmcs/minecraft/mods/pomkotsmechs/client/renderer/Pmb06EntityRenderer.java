package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.Bones;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.Pmb06EntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.PomkotsCustomAnimations;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.Pmb06Entity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.phys.AABB;

public class Pmb06EntityRenderer extends PomkotsGeoEntityRenderer<Pmb06Entity, LivingEntityRenderState> {
    public Pmb06EntityRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new Pmb06EntityModel());
        // PORT-NOTE(26.3): 4.x assigned this constant scale in preApplyRenderLayers every frame.
        withScale(Pmb06Entity.DEFAULT_SCALE, Pmb06Entity.DEFAULT_SCALE);
    }

    @Override
    public void addRenderData(Pmb06Entity entity, Void relatedObject, LivingEntityRenderState renderState, float partialTick) {
        super.addRenderData(entity, relatedObject, renderState, partialTick);
        RenderUtils.putBars(renderState, RenderUtils.captureBossBars(entity, 30));
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
        updateLaserBones(snapshots);
        PomkotsCustomAnimations.apply(getGeoModel(), renderPassInfo, snapshots);
    }

    @Override
    public void postRenderPass(RenderPassInfo<LivingEntityRenderState> renderPassInfo, SubmitNodeCollector renderTasks) {
        super.postRenderPass(renderPassInfo, renderTasks);
        RenderUtils.submitBars(renderPassInfo, renderTasks);
    }

    private void updateLaserBones(BoneSnapshots snapshots) {
        BoneSnapshot laserBeamBone = snapshots.get("beam").orElse(null);
        if (laserBeamBone == null) {
            return;
        }

        Bones.setHidden(laserBeamBone, true);
    }

    // PORT-NOTE(26.3): Entity#getBoundingBoxForCulling() is now a renderer hook; the boss keeps its own box.
    @Override
    protected AABB getBoundingBoxForCulling(Pmb06Entity entity, float partialTick) {
        return entity.getBoundingBoxForCulling();
    }
}
