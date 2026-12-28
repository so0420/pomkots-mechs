package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.geckolib.util.RenderUtil;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.GpuTexture;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.GlowGeometry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.ARGB;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * FIX(26.3): GeckoLib 4 (AutoGlowingTexture + GeoGlowingTextureMeta.createImageMask) preprocessed every base/_glowmask
 * pair when the glow layer first used it: each non-zero mask pixel became (base RGB, mask alpha) -- or the unchanged
 * base pixel when the mask alpha is 0 -- in the glow texture, and the base pixel was erased (set to 0). GeckoLib 5
 * draws the raw _glowmask.png over the untouched base instead, so glow areas showed the lit base texture underneath
 * and partial-alpha mask pixels no longer let the world show through. This layer redoes the 4.x preprocessing at
 * runtime (base texture overwritten on the GPU, glow texture registered as a DynamicTexture) and lets GeckoLib 5
 * render the result with its usual emissive render type. Reprocessed after a resource reload (new base GpuTexture).
 */
public class PomkotsGlowingGeoLayer<T extends GeoAnimatable, O, R extends GeoRenderState> extends AutoGlowingGeoLayer<T, O, R> {
    private static final Map<Identifier, Processed> PROCESSED = new HashMap<>();

    /**
     * FIX(26.3): GeckoLib 4 drew the glow layer with the translucent emissive shader (alpha below 0.1 discarded), depth
     * writes and back-face culling. GeckoLib 5 uses RenderTypes.eyes (no depth writes) on Linux/macOS and, on Windows, a
     * pipeline without depth writes or culling. Huge scaled effect cubes such as the pile bunker burst (pileeffek, scale
     * 25) then drew every face, front and back, over each other and showed up as large translucent sheets. This
     * pipeline restores the 4.x state on every OS.
     */
    private static final RenderPipeline GLOW_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.MATRICES_FOG_LIGHT_DIR_SNIPPET)
                    .withLocation(PomkotsMechs.id("pipeline/glowing_layer"))
                    .withVertexShader("core/entity")
                    .withFragmentShader("core/entity")
                    .withShaderDefine("ALPHA_CUTOUT", 0.1F)
                    .withShaderDefine("EMISSIVE")
                    .withShaderDefine("NO_OVERLAY")
                    .withShaderDefine("NO_CARDINAL_LIGHTING")
                    .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
                    .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                    .withVertexBinding(0, DefaultVertexFormat.ENTITY)
                    .withPrimitiveTopology(PrimitiveTopology.QUADS)
                    .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, true))
                    .withCull(true)
                    .build());
    private static final Map<Identifier, RenderType> RENDER_TYPES = new HashMap<>();

    /** {@code geometry} is null exactly when {@code glowTexture} is. */
    private record Processed(GpuTexture baseTexture, @Nullable Identifier glowTexture, @Nullable GlowGeometry geometry) {}

    public PomkotsGlowingGeoLayer(GeoRenderer<T, O, R> renderer) {
        super(renderer);
    }

    @Override
    protected Identifier getTextureResource(R renderState) {
        Identifier glow = getOrProcess(this.renderer.getTextureLocation(renderState)).glowTexture();
        return glow != null ? glow : super.getTextureResource(renderState);
    }

    @Override
    protected @Nullable RenderType getRenderType(R renderState) {
        // 4.x: a base texture without a glowmask produced an empty glow texture, i.e. nothing visible.
        Identifier glow = getOrProcess(this.renderer.getTextureLocation(renderState)).glowTexture();
        if (glow == null) {
            return null;
        }
        // Invisible and glowing (outline) entities keep GeckoLib's handling.
        if (isInvisibleOrOutlined(renderState)) {
            return super.getRenderType(renderState);
        }
        return emissive(glow);
    }

    private static boolean isInvisibleOrOutlined(GeoRenderState renderState) {
        return renderState instanceof EntityRenderState entityState && (entityState.isInvisible || entityState.appearsGlowing());
    }

    /**
     * Same pass as GeckoLib's (GeoRenderer.submitRenderTasks), but without the quads whose texels {@link #GLOW_PIPELINE}
     * discards anyway. That is more than 90% of a vehicle, which would be emitted, uploaded and depth sorted for nothing.
     */
    @Override
    public void submitRenderTask(RenderPassInfo<R> pass, SubmitNodeCollector renderTasks) {
        R renderState = pass.renderState();
        BakedGeoModel model = pass.model();
        if (!pass.willRender() || model.isMissingno() || isInvisibleOrOutlined(renderState)) {
            super.submitRenderTask(pass, renderTasks);
            return;
        }
        Processed processed = getOrProcess(this.renderer.getTextureLocation(renderState));
        if (processed.glowTexture() == null) {
            return;
        }
        GlowGeometry geometry = processed.geometry();
        int light = getBrightness(renderState);
        int overlay = pass.packedOverlay();
        int color = pass.renderColor();
        renderTasks.order(1).submitCustomGeometry(pass.poseStack(), emissive(processed.glowTexture()), (pose, vertices) -> {
            PoseStack poseStack = pass.poseStack();
            poseStack.pushPose();
            poseStack.last().set(pose);
            pass.renderPosed(() -> geometry.render(model, pass, vertices, light, overlay, color));
            poseStack.popPose();
        });
    }

    /** Full-bright render type for a texture that holds only the lights. */
    protected static RenderType emissive(Identifier glow) {
        return RENDER_TYPES.computeIfAbsent(glow, texture -> RenderType.create("pomkotsmechs_glowing_layer",
                RenderSetup.builder(GLOW_PIPELINE).withTexture("Sampler0", texture).sortOnUpload().createRenderSetup()));
    }

    private static Processed getOrProcess(Identifier base) {
        TextureManager textureManager = Minecraft.getInstance().getTextureManager();
        AbstractTexture baseTexture = textureManager.getTexture(base);
        GpuTexture baseGpuTexture = baseTexture.getTexture();
        Processed processed = PROCESSED.get(base);

        if (processed != null && processed.baseTexture() == baseGpuTexture) {
            return processed;
        }

        processed = process(base, baseTexture, baseGpuTexture, textureManager);
        PROCESSED.put(base, processed);
        return processed;
    }

    private static Processed process(Identifier base, AbstractTexture baseTexture, GpuTexture baseGpuTexture, TextureManager textureManager) {
        ResourceManager resourceManager = Minecraft.getInstance().getResourceManager();
        Optional<Resource> maskResource = resourceManager.getResource(RenderUtil.getEmissiveResource(base));

        if (maskResource.isEmpty()) {
            return new Processed(baseGpuTexture, null, null);
        }

        NativeImage glowImage = null;
        NativeImage baseImage = null;

        try {
            try (InputStream in = maskResource.get().open()) {
                glowImage = NativeImage.read(in);
            }

            boolean dynamicBase = baseTexture instanceof DynamicTexture;

            if (baseTexture instanceof DynamicTexture dynamicTexture) {
                baseImage = dynamicTexture.getPixels();
            }
            else {
                Optional<Resource> baseResource = resourceManager.getResource(base);

                if (baseResource.isEmpty()) {
                    glowImage.close();
                    return new Processed(baseGpuTexture, null, null);
                }

                try (InputStream in = baseResource.get().open()) {
                    baseImage = NativeImage.read(in);
                }
            }

            int[] glowPixels = applyMask(glowImage, baseImage);

            if (dynamicBase) {
                ((DynamicTexture) baseTexture).upload();
            }
            else {
                RenderSystem.getDevice().createCommandEncoder().writeToTexture(baseGpuTexture, baseImage);
                baseImage.close();
            }

            Identifier glow = PomkotsMechs.id("glowmask/" + base.getNamespace() + "/" + base.getPath());
            int glowWidth = glowImage.getWidth();
            int glowHeight = glowImage.getHeight();
            textureManager.register(glow, new DynamicTexture(glow::toString, glowImage));
            return new Processed(baseGpuTexture, glow, new GlowGeometry(glowPixels, glowWidth, glowHeight));
        }
        catch (IOException | RuntimeException e) {
            PomkotsMechs.LOGGER.warn("Failed to build the glow layer texture for {}", base, e);

            if (glowImage != null) {
                glowImage.close();
            }
            if (baseImage != null && !(baseTexture instanceof DynamicTexture)) {
                baseImage.close();
            }
            return new Processed(baseGpuTexture, null, null);
        }
    }

    /** Moves the masked pixels from the base image to the glow image. Returns the finished glow pixels, row by row (ABGR). */
    private static int[] applyMask(NativeImage glowImage, NativeImage baseImage) {
        int rowLength = glowImage.getWidth();
        int width = Math.min(rowLength, baseImage.getWidth());
        int height = Math.min(glowImage.getHeight(), baseImage.getHeight());
        int[] pixels = glowImage.getPixelsABGR();

        // the masks are almost empty
        for (int y = 0; y < height; y++) {
            for (int x = 0, i = y * rowLength; x < width; x++, i++) {
                int mask = pixels[i];

                if (mask == 0) {
                    continue;
                }

                int color = ARGB.toABGR(baseImage.getPixel(x, y));

                if ((mask >>> 24) > 0) {
                    color = (mask & 0xFF000000) | (color & 0x00FFFFFF);
                }

                pixels[i] = color;
                glowImage.setPixelABGR(x, y, color);
                baseImage.setPixelABGR(x, y, 0);
            }
        }

        return pixels;
    }
}
