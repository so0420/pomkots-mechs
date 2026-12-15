package grcmcs.minecraft.mods.pomkotsmechs.client.gui.pilot;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.gui.ImageButton;
import grcmcs.minecraft.mods.pomkotsmechs.entity.npc.trader.MechTraderEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.npc.trader.TraderInventory;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.util.ARGB;

public class PilotScreen extends AbstractContainerScreen<PilotMenu> {
    private static final Identifier TEXTURE_BUTTON = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/button_normal.png");
    private static final Identifier TEXTURE_PANEL_INV_PLAYER = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/inventory_player.png");
    private static final Identifier TEXTURE_PANEL_INV_MOB = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/inventory_mob.png");
    private static final Identifier TEXTURE_ITEM_CONTAINER = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/item_container.png");

    private static final int GUI_WIDTH = 480;
    private static final int GUI_HEIGHT = 270;

    private static final int BUTTON_WIDTH = 70;
    private static final int BUTTON_HEIGHT = 14;

    private static final int OFFER_WIDTH = 164;
    private static final int OFFER_HEIGHT = 120;

    private int offersOffsetX = 0;
    private int offersOffsetY = 0;

    private int playerInvX = 0;
    private int playerInvY = 0;
    private int playerInvWidth = 164;
    private int playerInvHeight = 94;

    public PilotScreen(
            PilotMenu menu,
            Inventory inventory,
            Component title
    ) {
        super(
                menu,
                inventory,
                title,
                GUI_WIDTH,
                GUI_HEIGHT
        );
    }

    @Override
    protected void init() {
        super.init();

        // =====================================================
        // INIT POSITIONS
        // =====================================================

        this.offersOffsetX = leftPos + 60;
        this.offersOffsetY = topPos + 35;

        this.playerInvX = leftPos + 260;
        this.playerInvY = topPos + 35;

        // =====================================================
        // INIT BUTTONS
        // =====================================================

        addRenderableWidget(
                new ImageButton(
                        playerInvX,
                        playerInvY + playerInvHeight + 10,
                        BUTTON_WIDTH,
                        BUTTON_HEIGHT,
                        TEXTURE_BUTTON,
                        0,
                        0,
                        BUTTON_WIDTH,
                        BUTTON_HEIGHT * 4,
                        Component.literal("Ride Mech"),
                        btn -> {
                            rideMech();
                        }
                )
        );
    }

    private void rideMech() {
        minecraft.gameMode
                .handleInventoryButtonClick(
                        menu.containerId,
                        0
                );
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
        renderOfferPanel(guiGraphics, partialTick, mouseX, mouseY);
        renderPlayerInventoryPanel(guiGraphics);
    }

    private void renderOfferPanel(
            GuiGraphicsExtractor guiGraphics,
            float partialTick,
            int mouseX,
            int mouseY) {

        renderBgTexture(TEXTURE_PANEL_INV_MOB, offersOffsetX, offersOffsetY, OFFER_WIDTH, OFFER_HEIGHT, guiGraphics);
        guiGraphics.text(
                font,
                "Mob Equipments",
                offersOffsetX + 18,
                offersOffsetY + 4,
                0xFFFFFFFF
        );

        int offsetX = offersOffsetX + 10;
        int offsetY = offersOffsetY + 15;

        renderMobEquipment("Pilot License", offsetX, offsetY, guiGraphics);

        offsetY += 18;
        renderMobEquipment("Pilot Role", offsetX, offsetY, guiGraphics);

        offsetY += 18;
        renderMobEquipment("Head", offsetX, offsetY, guiGraphics);

        offsetY += 18;
        renderMobEquipment("Chest", offsetX, offsetY, guiGraphics);

        offsetY += 18;
        renderMobEquipment("Legs", offsetX, offsetY, guiGraphics);

        offsetY += 18;
        renderMobEquipment("Feet", offsetX, offsetY, guiGraphics);
    }

    private void renderMobEquipment(String text, int x, int y, GuiGraphicsExtractor guiGraphics) {
        guiGraphics.text(
                font,
                text,
                x + 24,
                y + 5,
                0xFFFFFFFF
        );

        renderBgTexture(
                TEXTURE_ITEM_CONTAINER,
                x,
                y,
                16,
                16,
                guiGraphics);
    }

    private void renderPlayerInventoryPanel(
            GuiGraphicsExtractor guiGraphics) {
        renderBgTexture(TEXTURE_PANEL_INV_PLAYER, playerInvX, playerInvY, playerInvWidth, playerInvHeight, guiGraphics);
        guiGraphics.text(
                font,
                "Player Inventory",
                playerInvX + 18,
                playerInvY + 4,
                0xFFFFFFFF
        );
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

    @Override
    protected void extractLabels(
            GuiGraphicsExtractor guiGraphics,
            int mouseX,
            int mouseY
    ) {
    }
}