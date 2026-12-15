package grcmcs.minecraft.mods.pomkotsmechs.client.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

public final class MissionObjectiveHud {
    public static final MissionObjectiveHud INSTANCE = new MissionObjectiveHud();
    private MissionObjectiveHud() { }

    public void render(GuiGraphicsExtractor graphics, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        MissionHudManager.Objective data = MissionHudManager.objective();
        if (mc.gui.hud.isHidden() || data == null) return;
        float scale = 0.80F;
        int logicalScreenWidth = Math.round(graphics.guiWidth() / scale);
        int width = Math.min(190, logicalScreenWidth - 16);
        int height = 46;
        int x = logicalScreenWidth - width - 10;
        int y = 12;
        graphics.pose().pushMatrix();
        // PORT-NOTE(26.3): the GUI pose is 2D; the old Z=800 layering comes from the HUD element order.
        graphics.pose().scale(scale, scale);
        graphics.fill(x, y, x + width, y + height, 0x9908151D);
        graphics.text(mc.font, Component.literal("MISSION  ").append(data.mission()),
                x + 7, y + 6, 0xFF55DDF5, false);
        int lineY = y + 19;
        for (FormattedCharSequence line : mc.font.split(data.text(), width - 16)) {
            graphics.text(mc.font, line, x + 8, lineY, 0xFFD8E8EC, false);
            if ((lineY += 10) > y + 27) break;
        }
        String suffix = data.remainingTicks() >= 0 ? "  " + ((data.remainingTicks() + 19) / 20) + "s" : "";
        graphics.text(mc.font, data.progress().copy().append(suffix), x + 8, y + 34, 0xFF72F4E5, false);
        graphics.pose().popMatrix();
    }
}
