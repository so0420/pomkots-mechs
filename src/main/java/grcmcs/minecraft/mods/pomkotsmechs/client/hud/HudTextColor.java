package grcmcs.minecraft.mods.pomkotsmechs.client.hud;

/**
 * PORT-NOTE(26.3): 1.20.1 Font treated a text colour whose alpha byte was below 4 (for example a plain 0xRRGGBB) as opaque,
 * while 26.3 GuiGraphicsExtractor.text skips colours with alpha 0. Computed text colours go through {@link #legacy(int)} so
 * they look exactly as before.
 */
public final class HudTextColor {
    private HudTextColor() {
    }

    public static int legacy(int color) {
        return (color & 0xFC000000) == 0 ? color | 0xFF000000 : color;
    }
}
