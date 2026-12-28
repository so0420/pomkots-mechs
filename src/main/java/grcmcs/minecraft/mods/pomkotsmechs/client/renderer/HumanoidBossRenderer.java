package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.Bones;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.HumanoidBossModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.HumanoidBossEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.phys.AABB;

public class HumanoidBossRenderer<T extends HumanoidBossEntity> extends PomkotsGeoEntityRenderer<T, LivingEntityRenderState> {
    public HumanoidBossRenderer(EntityRendererProvider.Context context, String name) {
        super(context, new HumanoidBossModel<>(name));
        withRenderLayer(new PolyGlowLayer<>(this));
        withRenderLayer(new BossWeaponLayer<>(this));
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
        for (String bone : BossWeaponLayer.hiddenBones(renderPassInfo)) {
            snapshots.ifPresent(bone, snapshot -> Bones.setHidden(snapshot, true));
        }
    }

    @Override
    public void addRenderData(T entity, Void relatedObject, LivingEntityRenderState renderState, float partialTick) {
        super.addRenderData(entity, relatedObject, renderState, partialTick);
        RenderUtils.putBars(renderState, RenderUtils.captureBossBars(entity, 7));
    }

    @Override
    public void postRenderPass(RenderPassInfo<LivingEntityRenderState> renderPassInfo, SubmitNodeCollector renderTasks) {
        super.postRenderPass(renderPassInfo, renderTasks);
        RenderUtils.submitBars(renderPassInfo, renderTasks);
    }

    /** The death animation takes the place of the vanilla sideways fall. */
    @Override
    protected float getDeathMaxRotation(GeoRenderState renderState) {
        return 0;
    }

    @Override
    protected AABB getBoundingBoxForCulling(T entity, float partialTick) {
        return entity.getBoundingBoxForCulling();
    }
}
