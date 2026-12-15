package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;

public class ModRenderTypes {
    // 26.3 port: RenderType.create(name, format, mode, ..., CompositeState) -> RenderType.create(name, RenderSetup).
    // The entity cutout shader with back-face culling, lightmap and overlay is the vanilla ENTITY_CUTOUT_CULL pipeline.
    // PORT-NOTE(26.3): like 1.20.1 (texture state commented out) no texture is bound; this type is unused in the mod.
    public static final RenderType ENTITY_CULL = RenderType.create(
            "entity_cull",
            RenderSetup.builder(RenderPipelines.ENTITY_CUTOUT_CULL)
//                    .withTexture("Sampler0", Identifier.fromNamespaceAndPath("modid", "textures/entity/robot.png"))
                    .useLightmap() // ← 裏面カリング有効化！ (pipeline ENTITY_CUTOUT_CULL)
                    .useOverlay()
                    .createRenderSetup()
    );
}
