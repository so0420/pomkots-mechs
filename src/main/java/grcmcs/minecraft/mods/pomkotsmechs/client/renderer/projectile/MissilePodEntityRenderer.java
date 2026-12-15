package grcmcs.minecraft.mods.pomkotsmechs.client.renderer.projectile;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.Bones;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.projectile.MissilePodEntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.PomkotsGeoEntityRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.custom.MissilePodEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

public class MissilePodEntityRenderer extends PomkotsGeoEntityRenderer<MissilePodEntity, EntityRenderState> {
    private static final DataTicket<Float> X_ROT = DataTicket.create("pomkotsmechs_missilepod_x_rot", Float.class);
    private static final DataTicket<Float> Y_ROT = DataTicket.create("pomkotsmechs_missilepod_y_rot", Float.class);

    public MissilePodEntityRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new MissilePodEntityModel());
    }

    @Override
    public void addRenderData(MissilePodEntity animatable, Void relatedObject, EntityRenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        renderState.addGeckolibData(X_ROT, animatable.getXRot());
        renderState.addGeckolibData(Y_ROT, animatable.getYRot());
    }

    // was preApplyRenderLayers ("root" is not keyframed, so the 4.x write survived the animation pass)
    @Override
    public void adjustModelBonesForRender(RenderPassInfo<EntityRenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);

        var root = snapshots.get("root").get();
        Bones.setRotX(root, (float)Math.toRadians(renderPassInfo.getGeckolibData(X_ROT)));
        Bones.setRotY(root, (float)Math.toRadians(renderPassInfo.getGeckolibData(Y_ROT)));
    }
}
