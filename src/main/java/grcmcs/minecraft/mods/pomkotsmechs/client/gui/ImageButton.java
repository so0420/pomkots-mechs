package grcmcs.minecraft.mods.pomkotsmechs.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import grcmcs.minecraft.mods.pomkotsmechs.mixin.MouseHandlerAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

public class ImageButton extends Button {

    private final Identifier texture;

    private final int texU;
    private final int texV;

    private final int texWidth;
    private final int texHeight;
    private Component label;

    public ImageButton(
            int x,
            int y,
            int width,
            int height,
            Identifier texture,
            int texU,
            int texV,
            int texWidth,
            int texHeight,

            Component label,

            OnPress onPress
    ) {
        super(
                x,
                y,
                width,
                height,
                label,
                onPress,
                DEFAULT_NARRATION
        );

        this.texture = texture;

        this.texU = texU;
        this.texV = texV;

        this.texWidth = texWidth;
        this.texHeight = texHeight;

        this.label = label;
    }

    public void setLabel(Component label) {
        this.label = label;
        setMessage(label);
    }

    @Override
    protected void extractContents(
            GuiGraphicsExtractor guiGraphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {

        // PORT-NOTE(26.3): GLFW is gone (SDL window). FIX(26.3): MouseHandler.isLeftPressed() is frozen while a screen
        // is open, so read the raw active button (same as the 1.20.1 glfwGetMouseButton(LEFT) query).
        MouseButtonInfo activeButton = ((MouseHandlerAccessor) Minecraft.getInstance().mouseHandler).pomkotsmechs$getActiveButton();
        boolean pressed =
                isHovered
                        && activeButton != null
                        && activeButton.button() == InputConstants.MOUSE_BUTTON_LEFT;

        int v = texV;

        if (!this.active) {
            v += height * 3;
        } else if (pressed) {
            v += height * 2;
        } else if (isHovered) {
            v += height;
        }

        guiGraphics.blit(
                RenderPipelines.GUI_TEXTURED,
                texture,
                getX(),
                getY(),
                texU,
                v,
                width,
                height,
                texWidth,
                texHeight,
                ARGB.white(0.9F)
        );

        // =========================
        // Text
        // =========================

        Font font = Minecraft.getInstance().font;

        int textWidth =
                font.width(label);

        int textX =
                getX()
                        + (width / 2)
                        - (textWidth / 2);

        int textY =
                getY()
                        + (height - 8) / 2;

        int color = 0xFFFFFFFF;

        if (!this.active) {
            color = 0xFF222222;

        } else if (pressed) {
            // 押下時に少しずらす
            textX += 1;
            textY += 1;
        }

        guiGraphics.text(
                font,
                label,
                textX,
                textY,
                color,
                false
        );

        renderBadge(guiGraphics);
    }

    private void renderBadge(
            GuiGraphicsExtractor graphics
    ) {
        if (badgeCount <= 0) {
            return;
        }

        int badgeX =
                getX()
                        + width
                        - 10;

        int badgeY =
                getY()
                        - 2;

        graphics.fill(
                badgeX,
                badgeY,
                badgeX + 10,
                badgeY + 10,
                0xFFFF0000
        );

        String text =
                badgeCount > 99
                        ? "!"
                        : String.valueOf(
                        badgeCount
                );

        graphics.centeredText(
                Minecraft.getInstance().font,
                text,
                badgeX + 5,
                badgeY + 1,
                0xFFFFFFFF
        );
    }

    private int badgeCount = 0;

    public void setBadgeCount(
            int badgeCount
    ) {
        this.badgeCount = badgeCount;
    }

    public int getBadgeCount() {
        return badgeCount;
    }
}
