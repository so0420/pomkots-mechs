package grcmcs.minecraft.mods.pomkotsmechs.client.hud;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
import org.jspecify.annotations.Nullable;

/**
 * PORT-NOTE(26.3): replaces the HUD's Tesselator/BufferUploader drawing with RenderSystem blend/cull/depth toggles.
 * Raw HUD geometry is submitted as a {@link GuiElementRenderState}; the old GL state lives in these pipelines.
 */
public final class HudPipelines {
    private HudPipelines() {
    }

    /** POSITION_COLOR triangles, default translucent blend (was defaultBlendFunc + TRIANGLES). */
    public static final RenderPipeline GUI_TRIANGLES = RenderPipelines.register(
            triangles(RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
                    .withLocation(PomkotsMechs.id("pipeline/gui_triangles"))));

    /** POSITION_COLOR triangles with GL_SRC_ALPHA, GL_ONE blending (was blendFunc(SRC_ALPHA, ONE)). */
    public static final RenderPipeline GUI_TRIANGLES_GLOW = RenderPipelines.register(
            triangles(RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
                    .withLocation(PomkotsMechs.id("pipeline/gui_triangles_glow"))
                    .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))));

    /** POSITION_COLOR quads, default translucent blend, no culling (was disableCull + QUADS). */
    public static final RenderPipeline GUI_QUADS_NO_CULL = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
                    .withLocation(PomkotsMechs.id("pipeline/gui_quads_no_cull"))
                    .withCull(false)
                    .build());

    /** Forces the pipelines to be registered during client init, before the first resource reload. */
    public static void init() {
    }

    private static RenderPipeline triangles(RenderPipeline.Builder builder) {
        builder.withPrimitiveTopology(PrimitiveTopology.TRIANGLES).withCull(false);
        // GUI rendering assumes quads unless the pipeline opts in to its own draw mode.
        ((FabricRenderPipeline.Builder) builder).withUsePipelineDrawModeForGui(true);
        return builder.build();
    }

    /** Submits position/colour vertices (x, y pairs in {@code xy}, one ARGB colour per vertex) with the current GUI pose. */
    public static void submit(GuiGraphicsExtractor graphics, RenderPipeline pipeline, float[] xy, int[] colors, int vertexCount) {
        if (vertexCount == 0) return;
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        ScreenRectangle scissor = graphics.scissorStack.peek();
        ScreenRectangle bounds = new ScreenRectangle(0, 0, graphics.guiWidth(), graphics.guiHeight()).transformMaxBounds(pose);
        if (scissor != null) bounds = scissor.intersection(bounds);
        graphics.guiRenderState.addGuiElement(new ColoredVerticesRenderState(pipeline, pose,
                java.util.Arrays.copyOf(xy, vertexCount * 2), java.util.Arrays.copyOf(colors, vertexCount), scissor, bounds));
    }

    public record ColoredVerticesRenderState(RenderPipeline pipeline, Matrix3x2fc pose, float[] xy, int[] colors,
                                             @Nullable ScreenRectangle scissorArea, @Nullable ScreenRectangle bounds)
            implements GuiElementRenderState {
        @Override
        public void buildVertices(VertexConsumer vertexConsumer) {
            for (int i = 0; i < colors.length; i++) {
                vertexConsumer.addVertexWith2DPose(pose, xy[i * 2], xy[i * 2 + 1]).setColor(colors[i]);
            }
        }

        @Override
        public TextureSetup textureSetup() {
            return TextureSetup.noTexture();
        }
    }

    /** Growable vertex buffer for {@link #submit}. */
    public static final class Vertices {
        private float[] xy = new float[64];
        private int[] colors = new int[32];
        private int count;

        public Vertices add(float x, float y, int r, int g, int b, int a) {
            if (count == colors.length) {
                colors = java.util.Arrays.copyOf(colors, count * 2);
                xy = java.util.Arrays.copyOf(xy, count * 4);
            }
            xy[count * 2] = x;
            xy[count * 2 + 1] = y;
            colors[count] = (a & 0xFF) << 24 | (r & 0xFF) << 16 | (g & 0xFF) << 8 | (b & 0xFF);
            count++;
            return this;
        }

        public void submit(GuiGraphicsExtractor graphics, RenderPipeline pipeline) {
            HudPipelines.submit(graphics, pipeline, xy, colors, count);
            count = 0;
        }
    }
}
