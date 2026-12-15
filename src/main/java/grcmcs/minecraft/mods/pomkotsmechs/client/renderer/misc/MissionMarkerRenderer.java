package grcmcs.minecraft.mods.pomkotsmechs.client.renderer.misc;

import grcmcs.minecraft.mods.pomkotsmechs.entity.PomkotsNoCulling;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import grcmcs.minecraft.mods.pomkotsmechs.entity.misc.MissionMarkerEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;

public final class MissionMarkerRenderer extends EntityRenderer<MissionMarkerEntity, MissionMarkerRenderer.State> {
    public MissionMarkerRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    public static final class State extends EntityRenderState {
        public int markerMode;
        public float closing;
        public float minX;
        public float minY;
        public float minZ;
        public float maxX;
        public float maxY;
        public float maxZ;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(MissionMarkerEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.markerMode = entity.markerMode();
        state.closing = entity.isClosing()
                ? Mth.clamp((entity.closingTicks() + partialTick) / 12.0F, 0.0F, 1.0F) : 0.0F;
        state.minX = entity.minX();
        state.minY = entity.minY();
        state.minZ = entity.minZ();
        state.maxX = entity.maxX();
        state.maxY = entity.maxY();
        state.maxZ = entity.maxZ();
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        if (state.markerMode == MissionMarkerEntity.REACHED_AREA) {
            float closing = state.closing;
            float minX = state.minX;
            float minY = state.minY;
            float minZ = state.minZ;
            float maxX = state.maxX;
            float maxY = Mth.lerp(closing, state.maxY, state.minY);
            float maxZ = state.maxZ;
            int alpha = Math.max(0, Math.round(82 * (1.0F - closing)));
            collector.submitCustomGeometry(poseStack, MissionMarkerRenderTypes.GLOWING_PANELS, (pose, panels) ->
                    renderSidePanels(pose, panels, minX, minY, minZ, maxX, maxY, maxZ, alpha));
        } else if (state.markerMode == MissionMarkerEntity.ITEM_ARROW) {
            collector.submitCustomGeometry(poseStack, MissionMarkerRenderTypes.GLOWING_PANELS, (pose, panels) ->
                    renderSidePanels(pose, panels,
                            -0.35F, 0.0F, -0.35F,
                            0.35F, 2.5F, 0.35F, 82));
        }
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }

    private static void renderSidePanels(PoseStack.Pose pose, VertexConsumer buffer,
                                         float minX, float minY, float minZ,
                                         float maxX, float maxY, float maxZ, int alpha) {
        int red = 26;
        int green = 255;
        int blue = 230;
        quad(buffer, pose, minX, minY, minZ, maxX, minY, minZ, maxX, maxY, minZ, minX, maxY, minZ,
                red, green, blue, alpha);
        quad(buffer, pose, maxX, minY, maxZ, minX, minY, maxZ, minX, maxY, maxZ, maxX, maxY, maxZ,
                red, green, blue, alpha);
        quad(buffer, pose, minX, minY, maxZ, minX, minY, minZ, minX, maxY, minZ, minX, maxY, maxZ,
                red, green, blue, alpha);
        quad(buffer, pose, maxX, minY, minZ, maxX, minY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ,
                red, green, blue, alpha);
    }

    private static void quad(VertexConsumer buffer, PoseStack.Pose pose,
                             float x1, float y1, float z1, float x2, float y2, float z2,
                             float x3, float y3, float z3, float x4, float y4, float z4,
                             int red, int green, int blue, int alpha) {
        buffer.addVertex(pose, x1, y1, z1).setColor(red, green, blue, alpha);
        buffer.addVertex(pose, x2, y2, z2).setColor(red, green, blue, alpha);
        buffer.addVertex(pose, x3, y3, z3).setColor(red, green, blue, alpha);
        buffer.addVertex(pose, x4, y4, z4).setColor(red, green, blue, alpha);
    }

    // PORT-NOTE(26.3): replaces the removed Entity.noCulling flag (see PomkotsNoCulling)
    @Override
    protected boolean affectedByCulling(MissionMarkerEntity entity) {
        if (entity instanceof PomkotsNoCulling n && n.isNoCulling()) return false;
        return super.affectedByCulling(entity);
    }
}
