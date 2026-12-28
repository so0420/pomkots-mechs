package grcmcs.minecraft.mods.pomkotsmechs.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/** Button drawn in the flat style of the mech workbench, sharp at any size. */
public class FlatButton extends Button {
    public FlatButton(int x, int y, int width, int height, Component label, OnPress onPress) {
        super(x, y, width, height, label, onPress, DEFAULT_NARRATION);
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        boolean lit = this.active && this.isHoveredOrFocused();
        int x = getX();
        int y = getY();
        guiGraphics.fill(x, y, x + width, y + height, lit ? 0xFF3F6480 : 0xFF283C4C);
        guiGraphics.fill(x + 1, y + 1, x + width - 1, y + 2, lit ? 0xFF5C88A8 : 0xFF3A5468);
        guiGraphics.outline(x, y, width, height, lit ? 0xFFA8D8F4 : 0xFF5A7890);
        GuiText.centered(guiGraphics, Minecraft.getInstance().font, getMessage().getString(),
                x + width / 2, y + (height - 8) / 2, width - 6, this.active ? 0xFFFFFFFF : 0xFF7A868E);
    }
}
