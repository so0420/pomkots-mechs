package grcmcs.minecraft.mods.pomkotsmechs.client.renderer.projectile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.projectile.MissileProjectileModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.custom.MissileGenericEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;

/** Lightweight one-buffer renderer for generic missiles. */
public class MissileGenericEntityRenderer extends EntityRenderer<MissileGenericEntity, MissileGenericEntityRenderer.State> {
    private static final Identifier TEXTURE =
            PomkotsMechs.id("textures/entity/missile2.png");
    private static final int FULL_BRIGHT = LightCoordsUtil.pack(15, 15);

    private final MissileProjectileModel model;

    public static class State extends EntityRenderState {
        public float scale;
        public float yaw;
        public float pitch;
    }

    public MissileGenericEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new MissileProjectileModel(MissileProjectileModel.createLayer().bakeRoot());
        this.shadowRadius = 0.0F;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(MissileGenericEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.scale = entity.getScale();
        // 1.20.1 received this as the entityYaw argument of render().
        state.yaw = Mth.lerp(partialTick, entity.yRotO, entity.getYRot());
        state.pitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        float scale = state.scale;
        poseStack.scale(scale, scale, scale);

        poseStack.rotateDegrees(Axis.YP, state.yaw);
        // MissileGeneric stores upward pitch as positive, while the vanilla model
        // coordinate system rotates +Z downward for a positive X rotation.
        poseStack.rotateDegrees(Axis.XP, -state.pitch);

        final int packedLight = state.lightCoords;
        final float ageInTicks = state.ageInTicks;
        collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(TEXTURE), (pose, buffer) -> {
            PoseStack modelPose = new PoseStack();
            modelPose.last().set(pose);
            model.renderToBuffer(modelPose, buffer, packedLight, OverlayTexture.NO_OVERLAY, -1);
            model.renderFlame(modelPose, buffer, FULL_BRIGHT, ageInTicks);
        });

        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }
}
