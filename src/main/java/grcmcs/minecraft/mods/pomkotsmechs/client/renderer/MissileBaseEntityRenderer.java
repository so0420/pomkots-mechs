package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.Bones;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.MissileBaseEntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.MissileBaseEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

public class MissileBaseEntityRenderer extends PomkotsGeoEntityRenderer<MissileBaseEntity, EntityRenderState> {
    /** PORT-NOTE(26.3): 4.x assigned the shared renderer scale from the entity in preApplyRenderLayers (applied from the next render); the scale is now per entity. */
    private static final DataTicket<Float> SCALE_WIDTH = DataTicket.create("pomkotsmechs_missile_base_scale_width", Float.class);
    private static final DataTicket<Float> SCALE_HEIGHT = DataTicket.create("pomkotsmechs_missile_base_scale_height", Float.class);

    /** PORT-NOTE(26.3): entity rotation (degrees) captured during extraction for the bone rotation below. */
    private static final DataTicket<Float> X_ROT = DataTicket.create("pomkotsmechs_missile_base_x_rot", Float.class);
    private static final DataTicket<Float> Y_ROT = DataTicket.create("pomkotsmechs_missile_base_y_rot", Float.class);

    public MissileBaseEntityRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new MissileBaseEntityModel());
        withRenderLayer(new PomkotsGlowingGeoLayer<>(this)); // FIX(26.3): 4.x glowmask preprocessing
    }

    @Override
    public void addRenderData(MissileBaseEntity animatable, Void relatedObject, EntityRenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        renderState.addGeckolibData(SCALE_HEIGHT, animatable.getScale());
        renderState.addGeckolibData(SCALE_WIDTH, animatable.getScale());
        renderState.addGeckolibData(X_ROT, animatable.getXRot());
        renderState.addGeckolibData(Y_ROT, animatable.getYRot());
    }

    @Override
    public void scaleModelForRender(RenderPassInfo<EntityRenderState> renderPassInfo, float widthScale, float heightScale) {
        super.scaleModelForRender(renderPassInfo,
                widthScale * renderPassInfo.getOrDefaultGeckolibData(SCALE_WIDTH, 1f),
                heightScale * renderPassInfo.getOrDefaultGeckolibData(SCALE_HEIGHT, 1f));
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<EntityRenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
        // PORT-NOTE(26.3): 4.x wrote the rotation before the animations ran, so a keyframed rotation replaced it.
        BoneSnapshot bone = snapshots.get("bone").get();
        if (!bone.hasRotation()) {
            Bones.setRotX(bone, (float)Math.toRadians(renderPassInfo.getOrDefaultGeckolibData(X_ROT, 0f)));
            Bones.setRotY(bone, (float)Math.toRadians(renderPassInfo.getOrDefaultGeckolibData(Y_ROT, 0f)));
        }
    }
}
