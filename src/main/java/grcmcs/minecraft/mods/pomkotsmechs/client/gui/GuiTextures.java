package grcmcs.minecraft.mods.pomkotsmechs.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

/** Drawing of the panel and card textures shared by the mod's screens. */
public final class GuiTextures {
    private GuiTextures() {}

    /** Draws a whole texture stretched to the given size. */
    public static void renderBgTexture(
            Identifier texture,
            int x, int y,
            int width, int height,
            float alpha,
            GuiGraphicsExtractor guiGraphics) {

        guiGraphics.blit(
                RenderPipelines.GUI_TEXTURED,
                texture,
                x,
                y,
                0,
                0,
                width,
                height,
                width,
                height,
                ARGB.white(alpha)
        );
    }
}
