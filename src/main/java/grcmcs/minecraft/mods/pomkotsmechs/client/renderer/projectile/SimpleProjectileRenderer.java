package grcmcs.minecraft.mods.pomkotsmechs.client.renderer.projectile;

import grcmcs.minecraft.mods.pomkotsmechs.entity.PomkotsNoCulling;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** One-pass, full-bright renderer for simple projectile meshes. */
public class SimpleProjectileRenderer<T extends Entity> extends EntityRenderer<T, SimpleProjectileRenderer.State> {
    private static final int FULL_BRIGHT = LightCoordsUtil.pack(15, 15);
    private final ProjectileModel model;
    private final Identifier texture;
    private final float scale;
    private final float lengthScale;
    private final boolean followsRotation;
    private final boolean usesVelocityYaw;

    /**
     * PORT-NOTE(26.3): vanilla EntityModel now requires a ModelPart root and a render state, which the
     * hand-built projectile meshes do not have, so projectile models implement this small interface instead.
     */
    public interface ProjectileModel {
        default void setupAnim(float ageInTicks) {
        }

        void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color);
    }

    public static class State extends EntityRenderState {
        public float yaw;
        public float pitch;
    }

    protected SimpleProjectileRenderer(EntityRendererProvider.Context context,
                                       ProjectileModel model,
                                       Identifier texture,
                                       float scale,
                                       boolean followsRotation) {
        this(context, model, texture, scale, 1.0F, followsRotation, false);
    }

    protected SimpleProjectileRenderer(EntityRendererProvider.Context context,
                                       ProjectileModel model,
                                       Identifier texture,
                                       float scale,
                                       boolean followsRotation,
                                       boolean usesVelocityYaw) {
        this(context, model, texture, scale, 1.0F, followsRotation, usesVelocityYaw);
    }

    protected SimpleProjectileRenderer(EntityRendererProvider.Context context,
                                       ProjectileModel model,
                                       Identifier texture,
                                       float scale,
                                       float lengthScale,
                                       boolean followsRotation,
                                       boolean usesVelocityYaw) {
        super(context);
        this.model = model;
        this.texture = texture;
        this.scale = scale;
        this.lengthScale = lengthScale;
        this.followsRotation = followsRotation;
        this.usesVelocityYaw = usesVelocityYaw;
        this.shadowRadius = 0.0F;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(T entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        if (followsRotation) {
            // 1.20.1 received this as the entityYaw argument of render().
            float entityYaw = Mth.lerp(partialTick, entity.yRotO, entity.getYRot());
            Vec3 velocity = entity.getDeltaMovement();
            double horizontal = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);
            state.pitch = velocity.lengthSqr() > 1.0E-10D
                    ? (float) -Math.toDegrees(Math.atan2(velocity.y, horizontal))
                    : entity.getXRot();
            state.yaw = usesVelocityYaw && velocity.lengthSqr() > 1.0E-10D
                    ? (float)Math.toDegrees(Math.atan2(velocity.x, velocity.z))
                    : entityYaw;
        }
        // 1.20.1 passed FULL_BRIGHT to super.render (name tag light).
        state.lightCoords = FULL_BRIGHT;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        if (followsRotation) {
            poseStack.rotateDegrees(Axis.YP, state.yaw);
            poseStack.rotateDegrees(Axis.XP, state.pitch);
        }
        // Apply the longitudinal scale in model-local space after aiming.
        poseStack.scale(scale, scale, scale * lengthScale);

        final float ageInTicks = state.ageInTicks;
        collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(texture), (pose, buffer) -> {
            PoseStack modelPose = new PoseStack();
            modelPose.last().set(pose);
            // The model is shared by all entities, so animate it right before drawing.
            model.setupAnim(ageInTicks);
            model.renderToBuffer(modelPose, buffer, FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1);
        });
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }

    // PORT-NOTE(26.3): replaces the removed Entity.noCulling flag (see PomkotsNoCulling)
    @Override
    protected boolean affectedByCulling(T entity) {
        if (entity instanceof PomkotsNoCulling n && n.isNoCulling()) return false;
        return super.affectedByCulling(entity);
    }
}
