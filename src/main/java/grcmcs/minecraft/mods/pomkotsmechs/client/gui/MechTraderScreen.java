package grcmcs.minecraft.mods.pomkotsmechs.client.gui;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.npc.trader.MechTraderEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.npc.trader.TraderInventory;
import grcmcs.minecraft.mods.pomkotsmechs.items.coin.AbstractPomCoinItem;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.ARGB;

public class MechTraderScreen extends AbstractContainerScreen<MechTraderMenu> {

    // =========================================================
    // TEXTURES
    // =========================================================

    private static final Identifier TEXTURE_BG_1 = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/background_hangar.png");
    private static final Identifier TEXTURE_BG_2 = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/background_gradient.png");
    private static final Identifier TEXTURE_BUTTON = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/button_normal.png");
    private static final Identifier TEXTURE_PANEL_INV_PLAYER = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/inventory_player.png");
    private static final Identifier TEXTURE_OFFERS_PANEL = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/mech_trader_offers.png");
    private static final Identifier TEXTURE_CARD = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/mech_trader_card.png");
    private static final Identifier TEXTURE_CARD_SELECTED = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/mech_trader_card_selected.png");

    // =========================================================
    // Component Settings
    // =========================================================

    private static final int GUI_WIDTH = 480;
    private static final int GUI_HEIGHT = 270;

    private static final int BUTTON_WIDTH = 70;
    private static final int BUTTON_HEIGHT = 14;

    private static final int CARD_WIDTH = 58;
    private static final int CARD_HEIGHT = 18;

    private static final int OFFER_WIDTH = 264;
    private static final int OFFER_HEIGHT = 198;

    private int offersOffsetX = 0;
    private int offersOffsetY = 0;

    private int panelWidth = 108;
    private int panelHeight = 160;

    private int playerInvX = 0;
    private int playerInvY = 0;
    private int playerInvWidth = 164;
    private int playerInvHeight = 94;

    // =========================================================
    // Other variables
    // =========================================================

    private int selectedOfferSlot = -1;
    private Button buyButton;
    private MechTraderEntity trader = null;

    public MechTraderScreen(
            MechTraderMenu menu,
            Inventory inventory,
            Component component
    ) {
        super(menu, inventory, component, GUI_WIDTH, GUI_HEIGHT);
    }

    @Override
    protected void init() {
        super.init();

        // =====================================================
        // INIT POSITIONS
        // =====================================================

        this.offersOffsetX = leftPos + 20;
        this.offersOffsetY = topPos + 35;

        this.playerInvX = leftPos + 310;
        this.playerInvY = topPos + 35;

        // =====================================================
        // INIT BUTTONS
        // =====================================================

        buyButton = addRenderableWidget(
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
                        Component.literal("Buy"),
                        btn -> {
                            buySelected();
                        }
                )
        );
    }

    @Override
    public void extractRenderState(
            GuiGraphicsExtractor guiGraphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {

        if (this.minecraft != null && this.minecraft.level != null && this.trader == null) {
            for (Entity entity : this.minecraft.level.entitiesForRendering()) {
                if (entity instanceof MechTraderEntity m) {
                    if ((short)(entity.getUUID().hashCode()) == this.menu.getEntityId()) {
                        this.trader = m;
                    }
                }
            }
        }

        super.extractRenderState(
                guiGraphics,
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
        guiGraphics.text(font, "Time Left: " + getRemainingTimeString(), offersOffsetX, offersOffsetY - 15, 0xFFFFFFFF, false);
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

    private void renderOfferPanel(
            GuiGraphicsExtractor guiGraphics,
            float partialTick,
            int mouseX,
            int mouseY) {

        renderBgTexture(TEXTURE_OFFERS_PANEL, offersOffsetX, offersOffsetY, OFFER_WIDTH, OFFER_HEIGHT, guiGraphics);

        for (MechTraderEntity.TraderCategory category
                : MechTraderEntity.TraderCategory.values()) {
            int col = category.ordinal();

            drawCenteredStringNoShadow(
                    guiGraphics,
                    font,
                    getCategoryString(category),
                    offersOffsetX + 5 + col * 65 + 31,
                    offersOffsetY + 4,
                    0xFFFFFFFF
            );

            for (int row = 0;
                 row < TraderInventory.OFFERS_PER_CATEGORY;
                 row++) {

                int offerSlot =
                        TraderInventory.getOfferSlot(
                                category,
                                row
                        );

                int priceSlot =
                        TraderInventory.getPriceSlot(
                                category,
                                row
                        );

                renderOfferCard(
                        guiGraphics,
                        offerSlot,
                        priceSlot,
                        col,
                        row,
                        mouseX,
                        mouseY
                );
            }
        }
    }

    private String getCategoryString(MechTraderEntity.TraderCategory category) {
        return switch (category) {
            case BLUEPRINT -> "Blue Print";
            case MATERIAL -> "Material";
            case CONSUMABLE -> "Consumable";
            case FOOD -> "Food";
        };
    }

    private void renderOfferCard(
            GuiGraphicsExtractor gg,
            int offerSlot,
            int priceSlot,
            int col,
            int row,
            int mouseX,
            int mouseY
    ) {
        Slot offer = menu.getSlot(offerSlot);
        Slot price = menu.getSlot(priceSlot);

        ItemStack offerStack =
                offer.getItem();

        ItemStack priceStack =
                price.getItem();

        if (offerStack.isEmpty()) {
            return;
        }

        int x = offersOffsetX + 5 + col * 65;
        int y = offersOffsetY + 17 + row * 22;

        boolean selected = selectedOfferSlot == offerSlot;

        if (selected) {
            renderBgTexture(TEXTURE_CARD_SELECTED, x, y, CARD_WIDTH, CARD_HEIGHT, gg);
        } else {
            renderBgTexture(TEXTURE_CARD, x, y, CARD_WIDTH, CARD_HEIGHT, gg);
        }

        drawCenteredStringNoShadow(
                gg,
                font,
                "=",
                x + 30,
                y + 6,
                0xFFFFFFFF
        );
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();

        for (MechTraderEntity.TraderCategory category
                : MechTraderEntity.TraderCategory.values()) {

            int col = category.ordinal();

            for (int row = 0;
                 row < TraderInventory.OFFERS_PER_CATEGORY;
                 row++) {

                int offerSlot =
                        TraderInventory.getOfferSlot(
                                category,
                                row
                        );

                int x = offersOffsetX + 5 + col * 65;
                int y = offersOffsetY + 17 + row * 22;

                if (isPointInside(
                        x,
                        y,
                        CARD_WIDTH,
                        CARD_HEIGHT,
                        mouseX,
                        mouseY
                )) {
                    if (!menu.getSlot(offerSlot)
                            .getItem()
                            .isEmpty()) {

                        selectedOfferSlot = offerSlot;
                    }

                    return true;
                }
            }
        }

        return super.mouseClicked(event, doubleClick);
    }

    private boolean isPointInside(
            int x,
            int y,
            int width,
            int height,
            double mouseX,
            double mouseY
    ) {
        return mouseX >= x
                && mouseX < x + width
                && mouseY >= y
                && mouseY < y + height;
    }

    private void buySelected() {
        if (selectedOfferSlot < 0) {
            return;
        } else if (menu.getSlot(selectedOfferSlot).getItem().is(PomkotsMechs.SOLD_ITEM.get())) {
            return;
        }

        minecraft.gameMode
                .handleInventoryButtonClick(
                        menu.containerId,
                        selectedOfferSlot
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

    @Override
    protected void extractTooltip(GuiGraphicsExtractor guiGraphics, int i, int j) {
        if (this.menu.getCarried().isEmpty() && this.hoveredSlot != null && this.hoveredSlot.hasItem() && !(this.hoveredSlot.getItem().getItem() instanceof AbstractPomCoinItem)) {
            super.extractTooltip(guiGraphics, i, j);
        }
    }

    public static void drawCenteredStringNoShadow(
            GuiGraphicsExtractor guiGraphics,
            Font font,
            String text,
            int centerX,
            int y,
            int color
    ) {
        int width = font.width(text);

        guiGraphics.text(
                font,
                text,
                centerX - width / 2,
                y,
                color,
                false
        );
    }

    public String getRemainingTimeString() {
        if (trader == null || trader.getDespawnTime() < 0) {
            return "--:--";
        }

        long despawnDayTime = trader.getDespawnTime();
        long currentDayTime = trader.level().getOverworldClockTime();

        long remainingTicks =
                Math.max(
                        0,
                        despawnDayTime - currentDayTime
                );

        int totalSeconds =
                (int)(remainingTicks / 20L);

        int minutes =
                totalSeconds / 60;

        int seconds =
                totalSeconds % 60;

        return String.format(
                "%02d:%02d",
                minutes,
                seconds
        );
    }
}
