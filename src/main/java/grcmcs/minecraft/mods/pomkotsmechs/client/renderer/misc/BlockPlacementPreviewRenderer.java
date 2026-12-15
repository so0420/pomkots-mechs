package grcmcs.minecraft.mods.pomkotsmechs.client.renderer.misc;

import grcmcs.minecraft.mods.pomkotsmechs.entity.PomkotsNoCulling;
import com.mojang.blaze3d.vertex.PoseStack;
import grcmcs.minecraft.mods.pomkotsmechs.entity.misc.BlockPlacementPreviewEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

public class BlockPlacementPreviewRenderer extends EntityRenderer<BlockPlacementPreviewEntity, BlockPlacementPreviewRenderer.State> {
    public BlockPlacementPreviewRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    public static class State extends EntityRenderState {
        public final List<BlockPos> positions = new ArrayList<>();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BlockPlacementPreviewEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.positions.clear();
        int q = entity.yawToQuarter(entity.getYRot());
        for (var bPos: entity.getCurrentPattern()){
            state.positions.add(entity.rotate(bPos, q));
        }
    }

    int i = 0;
    // PORT-NOTE(26.3): 1.20.1 RenderType.lines() was translucent with depth write -> RenderTypes.linesTranslucent().
    // Like 1.20.1, super is not called (no name tag).
    @Override
    public void submit(
            State state,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            CameraRenderState camera
    ) {
        poseStack.pushPose();

        poseStack.translate(0.0, 0.0, 0.0);

        final float lineWidth = LineBoxRenderer.defaultLineWidth();
        for (var bp: state.positions){
            poseStack.pushPose();
            poseStack.translate(bp.getX(), bp.getY(), bp.getZ());

            collector.submitCustomGeometry(poseStack, RenderTypes.linesTranslucent(), (pose, vc) ->
                    LineBoxRenderer.renderLineBox(
                            pose,
                            vc,
                            new AABB(0, 0, 0, 1, 1, 1),
                            0f, 1f, 0f, 1f,   // RGBA（緑）
                            lineWidth
                    ));

            poseStack.popPose();
        }

        poseStack.popPose();
    }

    // PORT-NOTE(26.3): replaces the removed Entity.noCulling flag (see PomkotsNoCulling)
    @Override
    protected boolean affectedByCulling(BlockPlacementPreviewEntity entity) {
        if (entity instanceof PomkotsNoCulling n && n.isNoCulling()) return false;
        return super.affectedByCulling(entity);
    }
}
