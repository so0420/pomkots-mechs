package grcmcs.minecraft.mods.pomkotsmechs.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Text that shrinks to the room it has, so that long translations stay inside their panel. */
final class GuiText {
    private GuiText() {
    }

    static void left(GuiGraphicsExtractor g, Font font, String text, int x, int y, int maxWidth, int color) {
        int width = font.width(text);
        if (width <= maxWidth) {
            g.text(font, text, x, y, color, false);
            return;
        }
        float scale = Math.max(0.7F, maxWidth / (float) width);
        String shown = width * scale > maxWidth ? font.plainSubstrByWidth(text, (int) (maxWidth / scale)) : text;
        g.pose().pushMatrix();
        g.pose().translate(x, y + 4 * (1 - scale));
        g.pose().scale(scale, scale);
        g.text(font, shown, 0, 0, color, false);
        g.pose().popMatrix();
    }

    static void right(GuiGraphicsExtractor g, Font font, String text, int right, int y, int maxWidth, int color) {
        left(g, font, text, right - Math.min(maxWidth, font.width(text)), y, maxWidth, color);
    }

    static void centered(GuiGraphicsExtractor g, Font font, String text, int centre, int y, int maxWidth, int color) {
        left(g, font, text, centre - Math.min(maxWidth, font.width(text)) / 2, y, maxWidth, color);
    }
}
