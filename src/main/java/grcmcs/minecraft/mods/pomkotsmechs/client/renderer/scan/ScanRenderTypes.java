package grcmcs.minecraft.mods.pomkotsmechs.client.renderer.scan;

import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;

import java.util.Optional;

/** PORT-NOTE(26.3): RenderType can no longer be subclassed; the composite states are now RenderPipelines. */
public final class ScanRenderTypes {

    /** 1.20.1 LineStateShard width of SCAN_HIGHLIGHT_LINES; now a per-vertex attribute. */
    public static final float SCAN_HIGHLIGHT_LINE_WIDTH = 2.0F;

    private ScanRenderTypes() {
    }

    // POSITION_COLOR quads, TRANSLUCENT, NO_CULL, LEQUAL depth test, COLOR_WRITE only, sorted:
    // identical to the vanilla DEBUG_QUADS pipeline (reverse-Z GEQUAL, no depth write).
    public static final RenderType SCAN_DOME =
            RenderType.create(
                    "pomkotsmechs_scan_dome",
                    RenderSetup.builder(RenderPipelines.DEBUG_QUADS).sortOnUpload().createRenderSetup()
            );

    // lines shader, VIEW_OFFSET_Z_LAYERING, TRANSLUCENT, NO_DEPTH_TEST, NO_CULL, COLOR_WRITE
    public static final RenderPipeline SCAN_HIGHLIGHT_LINES_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.LINES_SNIPPET)
                    .withLocation(PomkotsMechs.id("pipeline/scan_highlight_lines"))
                    .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                    .withDepthStencilState(Optional.empty())
                    .withCull(false)
                    .build());

    public static final RenderType SCAN_HIGHLIGHT_LINES =
            RenderType.create(
                    "pomkotsmechs_scan_highlight_lines",
                    RenderSetup.builder(SCAN_HIGHLIGHT_LINES_PIPELINE)
                            .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
                            .createRenderSetup()
            );
}
