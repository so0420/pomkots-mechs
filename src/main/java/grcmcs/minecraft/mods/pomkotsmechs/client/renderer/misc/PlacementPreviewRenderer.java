package grcmcs.minecraft.mods.pomkotsmechs.client.renderer.misc;

import grcmcs.minecraft.mods.pomkotsmechs.entity.PomkotsNoCulling;
import com.mojang.blaze3d.vertex.PoseStack;
import grcmcs.minecraft.mods.pomkotsmechs.entity.misc.PlacementPreviewEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;

public class PlacementPreviewRenderer
        extends EntityRenderer<PlacementPreviewEntity, EntityRenderState> {

    public PlacementPreviewRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    // PORT-NOTE(26.3): the unused render2() variant (9x9x9 box: line box into an entityTranslucentCull buffer plus a
    // wireframe) was dropped; it had no caller and line vertices cannot be written into an entity-format buffer any more.
int i = 0;
    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

    // PORT-NOTE(26.3): 1.20.1 RenderType.lines() was translucent with depth write -> RenderTypes.linesTranslucent().
    // Like 1.20.1, super is not called (no name tag).
    @Override
    public void submit(
            EntityRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            CameraRenderState camera
    ) {
        poseStack.pushPose();

        poseStack.translate(0.0, 0.0, 0.0);
        final float lineWidth = LineBoxRenderer.defaultLineWidth();
        collector.submitCustomGeometry(poseStack, RenderTypes.linesTranslucent(), (pose, vc) ->
                LineBoxRenderer.renderLineBox(
                        pose,
                        vc,
                        new AABB(-1, -1, -1, 1, 1, 1),
                        0f, 1f, 0f, 1f,
                        lineWidth
                ));

        poseStack.popPose();
    }

    // PORT-NOTE(26.3): replaces the removed Entity.noCulling flag (see PomkotsNoCulling)
    @Override
    protected boolean affectedByCulling(PlacementPreviewEntity entity) {
        if (entity instanceof PomkotsNoCulling n && n.isNoCulling()) return false;
        return super.affectedByCulling(entity);
    }
}
