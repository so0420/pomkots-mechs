package grcmcs.minecraft.mods.pomkotsmechs.client.renderer.parts;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.renderpearl.api.textures.GpuTexture;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.BasePartsItemModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Textures of a mech painted with a free RGB colour.
 * <p>
 * Every parts atlas has one file per preset colour, and the presets differ only where the paint is. Comparing them
 * gives the painted pixels of an atlas. For a custom colour those pixels take the chosen colour, shaded by the white
 * preset so panel lines, edges and wear stay visible; every other pixel (frame, joints, weapon metal, lights) is kept
 * as drawn. Tinting the whole white texture instead flattened all of that into one colour.
 * <p>
 * The result is a DynamicTexture per atlas and colour, built on first use and dropped when it is no longer drawn.
 */
public final class CustomPaintTextures {
    private static final String WHITE_FILE = "white.png";
    /** A pixel is paint when the presets disagree on it by more than this (0-255, per channel). */
    private static final int PAINT_THRESHOLD = 8;
    /** Share of the painted pixels of the white preset that are at most as bright as the one shown in the exact chosen colour. */
    private static final float REFERENCE_PERCENTILE = 0.9F;
    private static final int MAX_CACHED = 24;
    /** A texture used this recently may belong to the frame being built, so it is never dropped. */
    private static final long IN_USE_MILLIS = 250L;
    private static final long IDLE_MILLIS = 30_000L;

    private static final Map<Identifier, Template> TEMPLATES = new HashMap<>();
    private static final Map<Key, Painted> PAINTED = new HashMap<>();

    private record Key(Identifier white, int rgb) {}

    /** The white preset of one atlas; {@code pixels} is null when it could not be read. */
    private record Template(GpuTexture source, int width, int height, int @Nullable [] pixels, boolean[] paint, int reference) {}

    private static final class Painted {
        private final Identifier texture;
        private long lastUsed;

        private Painted(Identifier texture) {
            this.texture = texture;
        }
    }

    private CustomPaintTextures() {}

    /**
     * The texture to draw for a mech's texture colour: {@code texture} itself for a preset colour, its repainted copy
     * for a custom RGB colour ({@code texture} is then the white preset of the atlas).
     */
    public static Identifier forColor(Identifier texture, int textureColor) {
        if (!BasePartsItemModel.isCustomColor(textureColor) || !texture.getPath().endsWith("/" + WHITE_FILE)) {
            return texture;
        }

        Minecraft minecraft = Minecraft.getInstance();
        TextureManager textures = minecraft.getTextureManager();
        // a resource reload gives the white preset a new GPU texture
        GpuTexture source = textures.getTexture(texture).getTexture();
        Template template = TEMPLATES.get(texture);

        if (template == null || template.source() != source) {
            releaseAll(texture, textures);
            template = readTemplate(texture, source, minecraft.getResourceManager());
            TEMPLATES.put(texture, template);
        }
        if (template.pixels() == null) {
            return texture;
        }

        int rgb = textureColor & 0xFFFFFF;
        long now = System.nanoTime() / 1_000_000L;
        Key key = new Key(texture, rgb);
        Painted painted = PAINTED.get(key);

        if (painted == null) {
            evict(textures, now);
            painted = new Painted(paint(template, texture, rgb, textures));
            PAINTED.put(key, painted);
        }

        painted.lastUsed = now;
        return painted.texture;
    }

    private static Identifier paint(Template template, Identifier white, int rgb, TextureManager textures) {
        int[] red = shades((rgb >> 16) & 0xFF, template.reference());
        int[] green = shades((rgb >> 8) & 0xFF, template.reference());
        int[] blue = shades(rgb & 0xFF, template.reference());
        int[] pixels = template.pixels();
        boolean[] paint = template.paint();
        int width = template.width();
        NativeImage image = new NativeImage(width, template.height(), false);

        for (int i = 0; i < pixels.length; i++) {
            int pixel = pixels[i];

            if (paint[i]) {
                pixel = (pixel & 0xFF000000) | (red[(pixel >> 16) & 0xFF] << 16) | (green[(pixel >> 8) & 0xFF] << 8) | blue[pixel & 0xFF];
            }

            image.setPixel(i % width, i / width, pixel);
        }

        Identifier id = PomkotsMechs.id("custom_paint/" + String.format(Locale.ROOT, "%06x", rgb) + "/" + white.getNamespace() + "/" + white.getPath());
        textures.register(id, new DynamicTexture(id::toString, image));
        return id;
    }

    /** One colour channel for every brightness of the white preset; {@code reference} maps to the channel itself. */
    private static int[] shades(int channel, int reference) {
        int[] shades = new int[256];

        for (int brightness = 0; brightness < 256; brightness++) {
            shades[brightness] = Math.min(255, (channel * brightness + reference / 2) / reference);
        }

        return shades;
    }

    private static Template readTemplate(Identifier white, GpuTexture source, ResourceManager resources) {
        String folder = white.getPath().substring(0, white.getPath().length() - WHITE_FILE.length());

        try {
            int width;
            int height;
            int[] pixels;

            try (NativeImage image = read(resources, white)) {
                if (image == null) {
                    throw new IOException("missing texture");
                }
                width = image.getWidth();
                height = image.getHeight();
                pixels = image.getPixels();
            }

            // lowest and highest value of every channel across the presets
            int[] low = pixels.clone();
            int[] high = pixels.clone();
            int compared = 0;

            for (String preset : presetsToCompare()) {
                try (NativeImage image = read(resources, white.withPath(folder + preset + ".png"))) {
                    if (image == null || image.getWidth() != width || image.getHeight() != height) {
                        continue;
                    }

                    int[] other = image.getPixels();

                    for (int i = 0; i < other.length; i++) {
                        low[i] = perChannel(low[i], other[i], true);
                        high[i] = perChannel(high[i], other[i], false);
                    }
                    compared++;
                }
            }

            boolean[] paint = new boolean[pixels.length];
            int[] histogram = new int[256];
            int painted = 0;

            for (int i = 0; i < pixels.length; i++) {
                int pixel = pixels[i];

                if ((pixel >>> 24) == 0) {
                    continue;
                }
                // without other presets to compare with, the whole texture takes the colour
                if (compared == 0 || spread(low[i], high[i]) > PAINT_THRESHOLD) {
                    paint[i] = true;
                    histogram[Math.max((pixel >> 16) & 0xFF, Math.max((pixel >> 8) & 0xFF, pixel & 0xFF))]++;
                    painted++;
                }
            }

            int reference = 255;
            int seen = 0;

            for (int brightness = 0; brightness < 256; brightness++) {
                seen += histogram[brightness];
                if (seen >= painted * REFERENCE_PERCENTILE) {
                    reference = brightness;
                    break;
                }
            }

            return new Template(source, width, height, pixels, paint, Math.max(1, reference));
        }
        catch (IOException | RuntimeException e) {
            PomkotsMechs.LOGGER.warn("Failed to prepare the custom paint texture for {}", white, e);
            return new Template(source, 0, 0, null, new boolean[0], 255);
        }
    }

    /** Presets whose only difference to each other is the paint. "rusty" also weathers the bare metal. */
    private static List<String> presetsToCompare() {
        return BasePartsItemModel.BASE_COLORS.stream()
                .filter(color -> !color.equals("white") && !color.equals("rusty"))
                .toList();
    }

    private static @Nullable NativeImage read(ResourceManager resources, Identifier texture) throws IOException {
        Optional<Resource> resource = resources.getResource(texture);

        if (resource.isEmpty()) {
            return null;
        }

        try (InputStream in = resource.get().open()) {
            return NativeImage.read(in);
        }
    }

    private static int perChannel(int a, int b, boolean lowest) {
        int red = pick((a >> 16) & 0xFF, (b >> 16) & 0xFF, lowest);
        int green = pick((a >> 8) & 0xFF, (b >> 8) & 0xFF, lowest);
        int blue = pick(a & 0xFF, b & 0xFF, lowest);
        return (red << 16) | (green << 8) | blue;
    }

    private static int pick(int a, int b, boolean lowest) {
        return lowest ? Math.min(a, b) : Math.max(a, b);
    }

    private static int spread(int low, int high) {
        return Math.max(((high >> 16) & 0xFF) - ((low >> 16) & 0xFF),
                Math.max(((high >> 8) & 0xFF) - ((low >> 8) & 0xFF), (high & 0xFF) - (low & 0xFF)));
    }

    /**
     * Dragging a colour slider asks for a new colour every frame. Textures that were not drawn for a while go, and
     * above the cap the least recently used ones too -- but never one that may belong to the frame being built.
     */
    private static void evict(TextureManager textures, long now) {
        Iterator<Painted> idle = PAINTED.values().iterator();

        while (idle.hasNext()) {
            Painted painted = idle.next();

            if (now - painted.lastUsed > IDLE_MILLIS) {
                textures.release(painted.texture);
                idle.remove();
            }
        }

        while (PAINTED.size() >= MAX_CACHED) {
            Map.Entry<Key, Painted> oldest = null;

            for (Map.Entry<Key, Painted> entry : PAINTED.entrySet()) {
                if (oldest == null || entry.getValue().lastUsed < oldest.getValue().lastUsed) {
                    oldest = entry;
                }
            }
            if (oldest == null || now - oldest.getValue().lastUsed <= IN_USE_MILLIS) {
                return;
            }

            textures.release(oldest.getValue().texture);
            PAINTED.remove(oldest.getKey());
        }
    }

    private static void releaseAll(Identifier white, TextureManager textures) {
        Iterator<Map.Entry<Key, Painted>> entries = PAINTED.entrySet().iterator();

        while (entries.hasNext()) {
            Map.Entry<Key, Painted> entry = entries.next();

            if (entry.getKey().white().equals(white)) {
                textures.release(entry.getValue().texture);
                entries.remove();
            }
        }
    }
}
