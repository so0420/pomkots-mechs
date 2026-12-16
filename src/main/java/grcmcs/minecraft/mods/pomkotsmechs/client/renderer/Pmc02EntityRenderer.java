package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.Bones;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.Pmc02EntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.carrier.Pmc02Entity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class Pmc02EntityRenderer extends PomkotsGeoEntityRenderer<Pmc02Entity, LivingEntityRenderState> {
    /** PORT-NOTE(26.3): 4.x assigned the shared renderer scale from the entity in preApplyRenderLayers (applied from the next render); the scale is now per entity. */
    private static final DataTicket<Float> SCALE_WIDTH = DataTicket.create("pomkotsmechs_pmc02_scale_width", Float.class);
    private static final DataTicket<Float> SCALE_HEIGHT = DataTicket.create("pomkotsmechs_pmc02_scale_height", Float.class);

    /** PORT-NOTE(26.3): entity rotation (degrees) captured during extraction for the bone rotation below. */
    private static final DataTicket<Float> Y_ROT = DataTicket.create("pomkotsmechs_pmc02_y_rot", Float.class);

    public Pmc02EntityRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new Pmc02EntityModel());
        withRenderLayer(new PomkotsGlowingGeoLayer<>(this)); // FIX(26.3): 4.x glowmask preprocessing
    }

    @Override
    public void addRenderData(Pmc02Entity animatable, Void relatedObject, LivingEntityRenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        renderState.addGeckolibData(SCALE_HEIGHT, animatable.scale);
        renderState.addGeckolibData(SCALE_WIDTH, animatable.scale);
        renderState.addGeckolibData(Y_ROT, animatable.getYRot());
    }

    @Override
    public void scaleModelForRender(RenderPassInfo<LivingEntityRenderState> renderPassInfo, float widthScale, float heightScale) {
        super.scaleModelForRender(renderPassInfo,
                widthScale * renderPassInfo.getOrDefaultGeckolibData(SCALE_WIDTH, 1f),
                heightScale * renderPassInfo.getOrDefaultGeckolibData(SCALE_HEIGHT, 1f));
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
        // PORT-NOTE(26.3): 4.x wrote the rotation before the animations ran, so a keyframed rotation replaced it.
        BoneSnapshot root = snapshots.get("root").get();
        if (!root.hasRotation()) {
            Bones.setRotY(root, (float)Math.toRadians(renderPassInfo.getOrDefaultGeckolibData(Y_ROT, 0f)));
        }
    }
}
