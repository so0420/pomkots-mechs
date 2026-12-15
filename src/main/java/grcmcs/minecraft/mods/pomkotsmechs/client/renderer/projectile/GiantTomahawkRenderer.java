package grcmcs.minecraft.mods.pomkotsmechs.client.renderer.projectile;

import grcmcs.minecraft.mods.pomkotsmechs.entity.PomkotsNoCulling;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.projectile.GiantTomahawkModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.custom.GiantTomahawkEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

public class GiantTomahawkRenderer extends EntityRenderer<GiantTomahawkEntity, GiantTomahawkRenderer.State> {
    private static final Identifier TEMPORARY_TEXTURE =
            PomkotsMechs.id("textures/entity/projectile/giant_tomahawk.png");
    private static final float SPIN_DEGREES_PER_TICK = 72.0F;
    private static final float STUCK_ANGLE_DEGREES = -45.0F;

    private final GiantTomahawkModel model;

    public static class State extends EntityRenderState {
        public float flightYaw;
        public boolean stuck;
        public float xRot;
    }

    public GiantTomahawkRenderer(EntityRendererProvider.Context context) {
        super(context);
        model = new GiantTomahawkModel(GiantTomahawkModel.createBodyLayer().bakeRoot());
        shadowRadius = 0.8F;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(GiantTomahawkEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.flightYaw = entity.getFlightYaw();
        state.stuck = entity.isStuck();
        state.xRot = entity.getXRot();
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();

        // Use the exact yaw supplied by KintokiItem. The minus sign converts
        // Minecraft yaw to the model's +Z-forward coordinate system.
        poseStack.rotateDegrees(Axis.YP, -state.flightYaw);
        if (state.stuck) {
            // With the recommended Blockbench orientation, this leaves the axe head down at 45 degrees.
            poseStack.rotateDegrees(Axis.XP, STUCK_ANGLE_DEGREES);
        } else {
            float spin = state.ageInTicks * SPIN_DEGREES_PER_TICK;
            poseStack.rotateDegrees(Axis.XP, -state.xRot + spin);
        }

        final int packedLight = state.lightCoords;
        collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(getTextureLocation()), (pose, vertexConsumer) -> {
            PoseStack modelPose = new PoseStack();
            modelPose.last().set(pose);
            model.renderToBuffer(
                    modelPose,
                    vertexConsumer,
                    packedLight,
                    OverlayTexture.NO_OVERLAY,
                    -1
            );
        });
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }

    public Identifier getTextureLocation() {
        return TEMPORARY_TEXTURE;
    }

    // PORT-NOTE(26.3): replaces the removed Entity.noCulling flag (see PomkotsNoCulling)
    @Override
    protected boolean affectedByCulling(GiantTomahawkEntity entity) {
        if (entity instanceof PomkotsNoCulling n && n.isNoCulling()) return false;
        return super.affectedByCulling(entity);
    }
}
