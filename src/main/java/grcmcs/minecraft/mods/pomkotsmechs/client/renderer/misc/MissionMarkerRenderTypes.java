package grcmcs.minecraft.mods.pomkotsmechs.client.renderer.misc;

import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;

/** PORT-NOTE(26.3): RenderType can no longer be subclassed; the composite state is now a registered RenderPipeline. */
public final class MissionMarkerRenderTypes {
    private MissionMarkerRenderTypes() {
    }

    // POSITION_COLOR quads, ADDITIVE, NO_CULL, LEQUAL (reverse-Z: GEQUAL) depth test, COLOR_WRITE only, sorted
    public static final RenderPipeline GLOWING_PANELS_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
                    .withLocation(PomkotsMechs.id("pipeline/mission_marker_panels"))
                    .withColorTargetState(new ColorTargetState(BlendFunction.ADDITIVE))
                    .build());

    public static final RenderType GLOWING_PANELS = RenderType.create(
            "pomkotsmechs_mission_marker_panels",
            RenderSetup.builder(GLOWING_PANELS_PIPELINE).sortOnUpload().createRenderSetup()
    );
}
