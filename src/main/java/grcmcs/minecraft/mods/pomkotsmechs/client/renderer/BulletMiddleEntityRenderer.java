package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.Bones;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.BulletMiddleEntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.BulletMiddleEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

public class BulletMiddleEntityRenderer extends PomkotsGeoEntityRenderer<BulletMiddleEntity, EntityRenderState> {
    /** PORT-NOTE(26.3): entity rotation (degrees) captured during extraction for the bone rotation below. */
    private static final DataTicket<Float> X_ROT = DataTicket.create("pomkotsmechs_bullet_middle_x_rot", Float.class);
    private static final DataTicket<Float> Y_ROT = DataTicket.create("pomkotsmechs_bullet_middle_y_rot", Float.class);

    public BulletMiddleEntityRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new BulletMiddleEntityModel());
        withRenderLayer(new PomkotsGlowingGeoLayer<>(this)); // FIX(26.3): 4.x glowmask preprocessing
    }

    @Override
    public void addRenderData(BulletMiddleEntity animatable, Void relatedObject, EntityRenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        renderState.addGeckolibData(X_ROT, animatable.getXRot());
        renderState.addGeckolibData(Y_ROT, animatable.getYRot());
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
