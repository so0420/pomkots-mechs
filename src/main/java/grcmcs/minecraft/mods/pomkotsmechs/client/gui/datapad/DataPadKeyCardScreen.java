package grcmcs.minecraft.mods.pomkotsmechs.client.gui.datapad;

import grcmcs.minecraft.mods.pomkotsmechs.platform.Platform;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.gui.ImageButton;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.Pmvc01Entity;
import grcmcs.minecraft.mods.pomkotsmechs.items.KeycardItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.datapad.PomkotsDatapadItem;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.util.ARGB;

public class DataPadKeyCardScreen
        extends AbstractContainerScreen<DataPadKeyCardMenu> {
    // =========================================================
    // TEXTURES
    // =========================================================

    private static final Identifier TEXTURE_PANEL_INV_PLAYER = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/inventory_player.png");
   private static final Identifier TEXTURE_ITEM_CONTAINER_KEYCARD = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/inventory_mech_keycard.png");

    // =========================================================
    // Component Settings
    // =========================================================

    private static final int GUI_WIDTH = 480;
    private static final int GUI_HEIGHT = 270;


    private int leftCardOffsetX = 0;
    private int leftCardOffsetY = 0;

    private int rightCardOffsetX = 0;
    private int rightCardOffsetY = 0;

    private static final int CARD_WIDTH = 164;
    private static final int CARD_HEIGHT = 130;

    public DataPadKeyCardScreen(
            DataPadKeyCardMenu menu,
            Inventory inventory,
            Component title
    ) {
        super(menu, inventory, title, GUI_WIDTH, GUI_HEIGHT);
    }

    @Override
    protected void init() {
        super.init();

        int offsetX = 20;
        int offsetY = 40;

        this.leftCardOffsetX = offsetX + 28;
        this.leftCardOffsetY = offsetY;
        this.rightCardOffsetX = offsetX + 28 + CARD_WIDTH + 28 + 28;
        this.rightCardOffsetY = offsetY;

    }

    @Override
    public void extractRenderState(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {
        super.extractRenderState(
                graphics,
                mouseX,
                mouseY,
                partialTick
        );
    }

    // PORT-NOTE(26.3): renderBg is no longer a hook; 1.20.1 AbstractContainerScreen.render drew it right before the widgets and slots.
    @Override
    public void extractContents(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBg(guiGraphics, partialTick, mouseX, mouseY);
        super.extractContents(guiGraphics, mouseX, mouseY, partialTick);
    }

    protected void renderBg(
            GuiGraphicsExtractor guiGraphics,
            float partialTick,
            int mouseX,
            int mouseY
    ) {
        renderBgTexture(
                TEXTURE_ITEM_CONTAINER_KEYCARD,
                leftCardOffsetX,
                leftCardOffsetY,
                164,
                170,
                guiGraphics
        );

        guiGraphics.text(
                font,
                "Put mech Key Cards here",
                leftCardOffsetX + 18,
                leftCardOffsetY + 4,
                0xFFFFFFFF
        );

        for (int i = 0; i < PomkotsDatapadItem.MAX_KEYCARD_SLOTS; i++) {
            if (i >= menu.slots.size()) {
                break;
            }

            if (menu.slots.get(i).getItem().getItem() instanceof KeycardItem) {
                var stack = menu.slots.get(i).getItem();
                String name = KeycardItem.getMechName(stack);
                if (!name.isEmpty()) {
                    guiGraphics.text(
                            font,
                            name,
                            leftCardOffsetX + 36,
                            leftCardOffsetY + 30 + i * 18 - 4,
                            0xFFFFFFFF
                    );
                }
            }
        }

        renderBgTexture(
                TEXTURE_PANEL_INV_PLAYER,
                rightCardOffsetX,
                leftCardOffsetY,
                164,
                94,
                guiGraphics
        );

        guiGraphics.text(
                font,
                "Player Inventory",
                rightCardOffsetX + 18,
                leftCardOffsetY + 4,
                0xFFFFFFFF
        );
    }

    @Override
    protected void extractLabels(
            GuiGraphicsExtractor guiGraphics,
            int mouseX,
            int mouseY
    ) {
    }

    private void renderBgTexture(
            Identifier texture,
            int x, int y,
            int width, int height,
            GuiGraphicsExtractor guiGraphics) {
        renderBgTexture(
                texture,
                x, y,
                width, height,
                0.5F,
                guiGraphics);
    }

    private void renderBgTexture(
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
                ARGB.white(alpha) // alpha
        );
    }
}
