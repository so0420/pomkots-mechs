package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import com.geckolib.util.RenderUtil;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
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

    private record Processed(GpuTexture baseTexture, @Nullable Identifier glowTexture) {}

    public PomkotsGlowingGeoLayer(GeoRenderer<T, O, R> renderer) {
        super(renderer);
    }

    @Override
    protected Identifier getTextureResource(R renderState) {
        Identifier glow = getOrCreateGlowTexture(this.renderer.getTextureLocation(renderState));
        return glow != null ? glow : super.getTextureResource(renderState);
    }

    @Override
    protected @Nullable RenderType getRenderType(R renderState) {
        // 4.x: a base texture without a glowmask produced an empty glow texture, i.e. nothing visible.
        if (getOrCreateGlowTexture(this.renderer.getTextureLocation(renderState)) == null) {
            return null;
        }
        return super.getRenderType(renderState);
    }

    private static @Nullable Identifier getOrCreateGlowTexture(Identifier base) {
        TextureManager textureManager = Minecraft.getInstance().getTextureManager();
        AbstractTexture baseTexture = textureManager.getTexture(base);
        GpuTexture baseGpuTexture = baseTexture.getTexture();
        Processed processed = PROCESSED.get(base);

        if (processed != null && processed.baseTexture() == baseGpuTexture) {
            return processed.glowTexture();
        }

        Identifier glow = process(base, baseTexture, baseGpuTexture, textureManager);
        PROCESSED.put(base, new Processed(baseGpuTexture, glow));
        return glow;
    }

    private static @Nullable Identifier process(Identifier base, AbstractTexture baseTexture, GpuTexture baseGpuTexture, TextureManager textureManager) {
        ResourceManager resourceManager = Minecraft.getInstance().getResourceManager();
        Optional<Resource> maskResource = resourceManager.getResource(RenderUtil.getEmissiveResource(base));

        if (maskResource.isEmpty()) {
            return null;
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
                    return null;
                }

                try (InputStream in = baseResource.get().open()) {
                    baseImage = NativeImage.read(in);
                }
            }

            int width = Math.min(glowImage.getWidth(), baseImage.getWidth());
            int height = Math.min(glowImage.getHeight(), baseImage.getHeight());

            for (int x = 0; x < width; x++) {
                for (int y = 0; y < height; y++) {
                    int mask = glowImage.getPixel(x, y);

                    if (mask == 0) {
                        continue;
                    }

                    int color = baseImage.getPixel(x, y);
                    int alpha = mask >>> 24;

                    if (alpha > 0) {
                        color = (alpha << 24) | (color & 0x00FFFFFF);
                    }

                    glowImage.setPixel(x, y, color);
                    baseImage.setPixel(x, y, 0);
                }
            }

            if (dynamicBase) {
                ((DynamicTexture) baseTexture).upload();
            }
            else {
                RenderSystem.getDevice().createCommandEncoder().writeToTexture(baseGpuTexture, baseImage);
                baseImage.close();
            }

            Identifier glow = PomkotsMechs.id("glowmask/" + base.getNamespace() + "/" + base.getPath());
            textureManager.register(glow, new DynamicTexture(glow::toString, glowImage));
            return glow;
        }
        catch (IOException | RuntimeException e) {
            PomkotsMechs.LOGGER.warn("Failed to build the glow layer texture for {}", base, e);

            if (glowImage != null) {
                glowImage.close();
            }
            if (baseImage != null && !(baseTexture instanceof DynamicTexture)) {
                baseImage.close();
            }
            return null;
        }
    }
}
