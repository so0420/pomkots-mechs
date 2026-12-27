package grcmcs.minecraft.mods.pomkotsmechs.client.gui;

import grcmcs.minecraft.mods.pomkotsmechs.platform.NetworkManager;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.BasePartsItemModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.Pmvc01Entity;
import grcmcs.minecraft.mods.pomkotsmechs.items.circuits.CircuitItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.circuits.CircuitItemStackHelper;
import grcmcs.minecraft.mods.pomkotsmechs.items.circuits.core.CircuitPrefix;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.BasePartsItem;
import grcmcs.minecraft.mods.pomkotsmechs.util.Utils;
import io.netty.buffer.Unpooled;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector2f;
import org.joml.Vector3f;

import java.util.List;

public class MechWorkbenchScreen extends AbstractContainerScreen<MechWorkbenchMenu> {

    // =========================================================
    // TEXTURES
    // =========================================================

    private static final Identifier TEXTURE_BG_1 = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/background_hangar.png");
    private static final Identifier TEXTURE_BG_2 = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/background_gradient.png");

    private static final Identifier TEXTURE_PANEL_INV_MECH = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/inventory_cargo.png");
    private static final Identifier TEXTURE_PANEL_INV_PLAYER = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/inventory_player.png");
    private static final Identifier TEXTURE_PANEL_SPEC = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/stats_panel.png");
    private static final Identifier TEXTURE_PANEL_CIRCUIT = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/inventory_circuits.png");

    private static final Identifier TEXTURE_ICON_AMMO = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/icon_ammo.png");
    private static final Identifier TEXTURE_ICON_FUEL = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/icon_fuel.png");
    private static final Identifier TEXTURE_ICON_REPAIR = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/icon_repair.png");

    private static Identifier icon(String name) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/icon_" + name + ".png");
    }

    /** Ghost icon of an empty equip slot, by mech inventory index. */
    private static final Identifier[] EQUIP_SLOT_ICONS = {
            icon("head"), icon("body"), icon("arms"), icon("legs"), icon("generator"), icon("booster"),
            icon("w_a_r"), icon("w_a_l"), icon("w_s_r"), icon("w_s_l"), icon("ext_1"), icon("ext_2"),
            TEXTURE_ICON_AMMO, TEXTURE_ICON_AMMO, TEXTURE_ICON_AMMO, TEXTURE_ICON_AMMO, TEXTURE_ICON_FUEL, TEXTURE_ICON_REPAIR
    };

    /** Lang key suffix of an equip slot's label and hint, by mech inventory index. */
    private static final String[] EQUIP_SLOT_NAMES = {
            "head", "body", "arm", "legs", "generator", "booster",
            "weapon_arm_r", "weapon_arm_l", "weapon_shld_r", "weapon_shld_l", "ext1", "ext2",
            "magazine", "magazine", "magazine", "magazine", "fuel", "repairkit"
    };

    private static final String LANG = "text.pomkotsmechs.gui.mechworkbench.";

    private static String tr(String key) {
        return Component.translatable(LANG + key).getString();
    }

    private static final Identifier TEXTURE_BUTTON = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/button_normal.png");

    private static final Identifier TEXTURE_WINDOW_TITLE = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/window_name.png");

    private static final Identifier TEXTURE_ROAD_CROSSHAIR = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/road/crosshair.png");
    private static final Identifier TEXTURE_ROAD_PART_INDICATOR_01 = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/road/part_indicator_01.png");
    private static final Identifier TEXTURE_ROAD_PART_INDICATOR_02 = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/road/part_indicator_02.png");
    private static final Identifier TEXTURE_ROAD_STAT_PANEL_SMALL = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/gui/mechworkbench/road/stats_panel_small.png");

    // =========================================================
    // Component Settings
    // =========================================================

    private static final int GUI_WIDTH = 480;
    private static final int GUI_HEIGHT = 270;

    private int panelX = 0;
    private int panelY = 0;

    private int panelWidth = 108;
    private int panelHeight = 160;





    private int cargoX = 0;
    private int cargoY = 0;
    private int cargoWidth = 164;
    private int cargoHeight = 90;

    private int playerInvX = 0;
    private int playerInvY = 0;
    private int playerInvWidth = 164;
    private int playerInvHeight = 94;

    private int specsX = 0;
    private int specsY = 0;
    private int specsWidth = 180;
    private int specsHeight = 56;

    private int slotSize = 18;
    private int slotSpacing = 20;

    private static final int BUTTON_WIDTH = 70;
    private static final int BUTTON_HEIGHT = 14;

    private static final int DROPDOWN_WIDTH = BUTTON_WIDTH;
    private static final int DROPDOWN_HEIGHT = BUTTON_HEIGHT;
    private static final int DROPDOWN_OFFSET_X = 400;
    private static final int DROPDOWN_OFFSET_Y = 15;

    private float modelYaw = -20f;
    private float modelPitch = -10f;

    private boolean draggingModel = false;

    private double lastMouseX;
    private double lastMouseY;

    private int modelAreaX = 112;
    private int modelAreaY = 25;

    private int modelAreaWidth = 200;
    private int modelAreaHeight = 150;

    private int modelScale = 20;

    // =========================================================
    // Scroll
    // =========================================================


    // =========================================================
    // Tabs
    // =========================================================





    // =========================================================
    // Visible Items
    // =========================================================


    // =========================================================
    // Other variables
    // =========================================================

    private Pmvc01Entity mech = null;

    private EditBox nameField;
    private boolean nameFieldInited = false;

    private Button renameButton;
    private Button generateCardButton;
    private Button repairMechButton;
    private Button autoSupply;
    private Button textureColorButton;
    private Button circuitButton;
    private ImageButton blockDestructionButton;

    private boolean isDropdownOpen = false;
    private List<String> options = BasePartsItemModel.BASE_COLORS;

    // ---- colour panel: preset swatches + free RGB sliders ----
    private static final int COLOR_PANEL_W = 116;
    private static final int COLOR_PANEL_H = 76;
    private static final int COLOR_SWATCH = 10;
    private static final int COLOR_SLIDER_X = 14;
    private static final int COLOR_SLIDER_W = 72;
    private static final int COLOR_SLIDER_Y = 20;
    private static final int COLOR_SLIDER_STEP = 12;
    /** Approximate paint colour of each preset texture set, for the swatches and as the sliders' starting point. */
    private static final int[] PRESET_SWATCHES = {
            0x8C8C8C, 0x4A4C50, 0xE4E4E0, 0xB23A32, 0x4F6A3C, 0x8DBB62, 0x3C5EA6, 0xD98230, 0x8A5A3C
    };
    private final int[] customRgb = {0x8C, 0x8C, 0x8C};
    private int draggingColorSlider = -1;
    private long lastColorSendMs = 0L;
    private String selectedOption = tr("color");

    private boolean circuitInvActive = false;

    public MechWorkbenchScreen(MechWorkbenchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, GUI_WIDTH, GUI_HEIGHT);

        this.titleLabelX = 44;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();

        // =====================================================
        // INIT POSITIONS
        // =====================================================

        this.panelX = leftPos + 8;
        this.panelY = topPos + 50;

        this.cargoX = leftPos + 310;
        this.cargoY = topPos + 35;

        this.playerInvX = leftPos + 310;
        this.playerInvY = topPos + 135;

        this.specsX = panelX + panelWidth + 7;
        this.specsY = panelY + panelHeight + slotSize * 2 + 5 - specsHeight;

        // =====================================================
        // INIT TEXT FIELDS
        // =====================================================

        nameField =
                new EditBox(
                        font,
                        panelX + 120,
                        this.topPos + DROPDOWN_OFFSET_Y,
                        80,
                        BUTTON_HEIGHT,
                        Component.translatable(LANG + "name")
                );

        nameField.setMaxLength(32);

        addRenderableWidget(nameField);

        // =====================================================
        // INIT BUTTONS
        // =====================================================

        circuitButton = addRenderableWidget(
                new ImageButton(
                        specsX + specsWidth - BUTTON_WIDTH - 5,
                        specsY + 2,
                        BUTTON_WIDTH,
                        BUTTON_HEIGHT,
                        TEXTURE_BUTTON,
                        0,
                        0,
                        BUTTON_WIDTH,
                        BUTTON_HEIGHT * 4,
                        Utils.string2Component("{text.pomkotsmechs.gui.mechworkbench.circuit}"),
                        btn -> {
                            circuitInvActive = !circuitInvActive;
                            menu.setActivationForCircuitSlots(circuitInvActive);
                        }
                )
        );

        renameButton = addRenderableWidget(
                new ImageButton(
                        panelX+ 120 + 80 + 5,
                        this.topPos + DROPDOWN_OFFSET_Y,
                        BUTTON_WIDTH,
                        BUTTON_HEIGHT,
                        TEXTURE_BUTTON,
                        0,
                        0,
                        BUTTON_WIDTH,
                        BUTTON_HEIGHT * 4,
                        Utils.string2Component("{text.pomkotsmechs.gui.mechworkbench.rename}"),
                        btn -> {
                            sendMechName(nameField.getValue());
                        }
                )
        );

        generateCardButton = addRenderableWidget(
                new ImageButton(
                        playerInvX,
                        this.topPos + DROPDOWN_OFFSET_Y,
                        BUTTON_WIDTH,
                        BUTTON_HEIGHT,
                        TEXTURE_BUTTON,
                        0,
                        0,
                        BUTTON_WIDTH,
                        BUTTON_HEIGHT * 4,
                        Utils.string2Component("{text.pomkotsmechs.gui.mechworkbench.getcard}"),
                        btn -> {
                            sendMechOperationAction(PomkotsMechs.PACKET_SECURITY_GENCARD);
                        }
                )
        );

        textureColorButton = addRenderableWidget(
                new ImageButton(
                        this.leftPos + DROPDOWN_OFFSET_X,
                        this.topPos + DROPDOWN_OFFSET_Y,
                        DROPDOWN_WIDTH,
                        DROPDOWN_HEIGHT,
                        TEXTURE_BUTTON,
                        0,
                        0,
                        DROPDOWN_WIDTH,
                        DROPDOWN_HEIGHT * 4,
                        Component.literal(selectedOption),
                        btn -> {
                            isDropdownOpen = !isDropdownOpen;
                            if (isDropdownOpen) {
                                syncColorPanelFromMech();
                            }
                        }
                )
        );

        var buttonBottom = panelY + panelHeight + slotSize + 16 + 4;

        repairMechButton = addRenderableWidget(
                new ImageButton(
                        playerInvX,
                        buttonBottom - BUTTON_HEIGHT,
                        BUTTON_WIDTH,
                        BUTTON_HEIGHT,
                        TEXTURE_BUTTON,
                        0,
                        0,
                        BUTTON_WIDTH,
                        BUTTON_HEIGHT * 4,
                        Utils.string2Component("{text.pomkotsmechs.gui.mechworkbench.repair}"),
                        btn -> {
                            sendMechOperationAction(PomkotsMechs.PACKET_REPAIR_MECH);
                        }
                )
        );

        autoSupply = addRenderableWidget(
                new ImageButton(
                        playerInvX + 90,
                        buttonBottom - BUTTON_HEIGHT,
                        BUTTON_WIDTH,
                        BUTTON_HEIGHT,
                        TEXTURE_BUTTON,
                        0,
                        0,
                        BUTTON_WIDTH,
                        BUTTON_HEIGHT * 4,
                        Utils.string2Component("{text.pomkotsmechs.gui.mechworkbench.autosupply}"),
                        btn -> {
                            sendMechOperationAction(PomkotsMechs.PACKET_AUTO_SUPPLY);
                        }
                )
        );

        blockDestructionButton = addRenderableWidget(
                new ImageButton(
                        playerInvX,
                        buttonBottom + 3,
                        90 + BUTTON_WIDTH,
                        BUTTON_HEIGHT,
                        TEXTURE_BUTTON,
                        0,
                        0,
                        90 + BUTTON_WIDTH,
                        BUTTON_HEIGHT * 4,
                        Component.empty(),
                        btn -> sendMechOperationAction(PomkotsMechs.PACKET_TOGGLE_BLOCK_DESTRUCTION)
                )
        );

        this.mech = null;

        this.menu.setActivationForCircuitSlots(false);
    }

    // =========================================================
    // Render Background
    // =========================================================

    // PORT-NOTE(26.3): renderBg is no longer a hook; extractContents calls it where 1.20.1 AbstractContainerScreen.render did.
    protected void renderBg(
            GuiGraphicsExtractor guiGraphics,
            float partialTick,
            int mouseX,
            int mouseY) {

        if (!nameFieldInited && this.mech != null && this.mech.hasCustomName()) {
            nameField.setValue(
                    this.mech.getCustomName().getString()
            );
            nameFieldInited = true;
        }

        if (this.mech != null) {
            blockDestructionButton.setLabel(Component.translatable(
                    LANG + (this.mech.isBlockDestructionEnabled() ? "blockdestruction.on" : "blockdestruction.off")));
        }

        if (menu.getMode() == MechWorkbenchMenu.MODE_VIEW) {
            renameButton.visible = false;
            generateCardButton.visible = false;
            repairMechButton.visible = false;
            textureColorButton.visible = false;
            nameField.active = false;
            // @TODO ROAD UI
//            modelAreaX = 10;
//            modelAreaY = 120;
//            modelAreaWidth = 200;
//            modelAreaHeight = 130;
//            modelScale = 30;
        }

        // =====================================================
        // Background
        // =====================================================

        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(0, 0);

        if (menu.getMode() == MechWorkbenchMenu.MODE_ASSEMBLE) {
            guiGraphics.blit(
                    RenderPipelines.GUI_TEXTURED,
                    TEXTURE_BG_1,
                    0,
                    0,
                    0F,
                    0F,
                    this.width,
                    this.height,
                    960,
                    540,
                    960,
                    540
            );
        }

        String title;
        if (menu.getMode() == MechWorkbenchMenu.MODE_VIEW) {
            title = tr("title.resupply");

            // @TODO ROAD UI
//            RenderSystem.setShaderTexture(0, TEXTURE_ROAD_CROSSHAIR);
//            RenderSystem.enableBlend();
//            guiGraphics.blit(
//                    TEXTURE_ROAD_CROSSHAIR,
//                    -15,30,
//                    GUI_WIDTH / 2,GUI_WIDTH / 2,
//                    0F,0F,
//                    640,647,
//                    640,647
//            );
//            RenderSystem.disableBlend();
        } else {
            title = tr("title.assemble");
        }

        guiGraphics.text(
                font,
                title,
                panelX,
                topPos + 15,
                0xFFFFFFFF,
                false
        );

//        RenderSystem.setShaderTexture(0, TEXTURE_WINDOW_TITLE);
//        guiGraphics.blit(
//                TEXTURE_WINDOW_TITLE,
//                0,
//                0,
//                0,
//                0,
//                176,
//                80,
//                176,
//                80
//        );

        renderCircuitSlotHighlights(guiGraphics);

        guiGraphics.pose().popMatrix();
    }

    private void renderCircuitSlotHighlights(
            GuiGraphicsExtractor guiGraphics
    ) {
        ItemStack carried =
                this.menu.getCarried();

        if (!(carried.getItem() instanceof CircuitItem)) {
            return;
        }

        CircuitPrefix carriedPrefix =
                CircuitItemStackHelper.getPrefixOrDefault(carried);

        for (Slot slot : this.menu.slots) {
            if (!(slot instanceof MechWorkbenchMenu.MechCircuitSlot circuitSlot)) {
                continue;
            }

            if (circuitSlot.isDisablePlace() || !circuitSlot.acceptsCircuitPrefix(carriedPrefix)) {
                continue;
            }

            /*
             * 空スロットだけ光らせたい場合。
             * 既に埋まっているスロットも「対応スロット」として光らせたいなら、
             * このifは消してOK。
             */
            if (slot.hasItem()) {
                continue;
            }

            int x =
                    this.leftPos + slot.x;

            int y =
                    this.topPos + slot.y;

            renderSlotHighlight(
                    guiGraphics,
                    x,
                    y
            );
        }
    }

    private static void renderSlotHighlight(
            GuiGraphicsExtractor guiGraphics,
            int x,
            int y
    ) {
        /*
         * ARGB
         * 0x80 = 半透明
         * 0x55FFFF00 = 黄色寄り
         */
        int fillColor =
                0x550000FF;

        int borderColor =
                0xCC5555FF;

        /*
         * スロット内側
         */
        guiGraphics.fill(
                x,
                y,
                x + 16,
                y + 16,
                fillColor
        );

        /*
         * 枠線
         */
        guiGraphics.fill(x - 1, y - 1, x + 17, y, borderColor);
        guiGraphics.fill(x - 1, y + 16, x + 17, y + 17, borderColor);
        guiGraphics.fill(x - 1, y, x, y + 16, borderColor);
        guiGraphics.fill(x + 16, y, x + 17, y + 16, borderColor);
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

    // =========================================================
    // Render
    // =========================================================

    // PORT-NOTE(26.3): the 1.20.1 render() is split over the 26.3 render hooks. The GUI has no depth buffer anymore, so
    // the old z layers (panels at z=100 under the slot items, specs panel at z=300 over them, tooltip/dropdown at z=400)
    // are reproduced by drawing order: model and z=100 panels in extractSlots before the items, the rest in
    // extractContents after the slots.
    private void findMech() {
        if (this.minecraft != null && this.minecraft.level != null && this.mech == null) {
            for (Entity entity : this.minecraft.level.entitiesForRendering()) {
                if (entity instanceof Pmvc01Entity m) {
                    if ((short)(entity.getUUID().hashCode()) == this.menu.getEntityId()) {
                        this.mech = m;
                    }
                }
            }
        }
    }

    @Override
    public void extractBackground(
            GuiGraphicsExtractor guiGraphics,
            int mouseX,
            int mouseY,
            float partialTick) {

        findMech();

        if (mech == null) {
            return;
        }

        super.extractBackground(guiGraphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void extractRenderState(
            GuiGraphicsExtractor guiGraphics,
            int mouseX,
            int mouseY,
            float partialTick) {

        findMech();

        if (mech == null) {
            return;
        }

        super.extractRenderState(guiGraphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void extractContents(
            GuiGraphicsExtractor guiGraphics,
            int mouseX,
            int mouseY,
            float partialTick) {

        this.renderBg(guiGraphics, partialTick, mouseX, mouseY);

        super.extractContents(guiGraphics, mouseX, mouseY, partialTick);

        // @TODO ROAD UI
//        if (menu.getMode() == MechWorkbenchMenu.MODE_ASSEMBLE) {
            guiGraphics.pose().pushMatrix();


            renderSpecsPanel(guiGraphics);

            guiGraphics.pose().popMatrix();

            // The button sits on the specs panel's title bar, which was just drawn over it.
            circuitButton.extractRenderState(guiGraphics, mouseX, mouseY, partialTick);
//        }

        if (menu.getMode() == MechWorkbenchMenu.MODE_ASSEMBLE) {
            nameField.extractRenderState(
                    guiGraphics,
                    mouseX,
                    mouseY,
                    partialTick
            );
        }

        if (isDropdownOpen) {
            renderColorPanel(guiGraphics, mouseX, mouseY);
        }
    }

    @Override
    protected void extractSlots(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY) {
        // slots are drawn relative to (leftPos, topPos); the panels use screen coordinates
        guiGraphics.pose().pushMatrix();
        guiGraphics.pose().translate(-this.leftPos, -this.topPos);

        // =====================================================
        // Mech 3D Model
        // =====================================================

        if (!circuitInvActive) {
            renderMech3DModel(guiGraphics);
        }

        // =====================================================
        // Main Panel
        // =====================================================

        guiGraphics.pose().pushMatrix();

        renderEquipPanel(guiGraphics);

        renderCargoPanel(guiGraphics);

        renderPlayerInventoryPanel(guiGraphics);

        renderCircuitInventoryPanel(guiGraphics);

        guiGraphics.pose().popMatrix();

        guiGraphics.pose().popMatrix();

        super.extractSlots(guiGraphics, mouseX, mouseY);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY) {
        if (!isDropdownOpen) {
            super.extractTooltip(guiGraphics, mouseX, mouseY);

            // An empty equip slot says what belongs in it.
            if (menu.getCarried().isEmpty()
                    && hoveredSlot instanceof MechWorkbenchMenu.MechEquipSlot
                    && !hoveredSlot.hasItem()) {
                guiGraphics.setTooltipForNextFrame(
                        font,
                        Component.translatable(LANG + "slot." + EQUIP_SLOT_NAMES[hoveredSlot.getContainerSlot()] + ".tip"),
                        mouseX,
                        mouseY
                );
            }
//            renderCustomTooltip(guiGraphics, mouseX, mouseY);
        }
    }

    // =========================================================
    // Render Parts Select Panel
    // =========================================================



    // =========================================================
    // Build Tabs
    // =========================================================





    // =========================================================
    // Render Parts Select Tabs
    // =========================================================





    private boolean mouseInRange(int mx, int my, int x1, int y1, int x2, int y2) {
        return mx >= x1 && mx <= x2
                && my >= y1 && my <= y2;
    }




    // =========================================================
    // Scrollbar
    // =========================================================




    // The cargo and the player inventory are two look-alike grids one above the other: each is drawn opaque, with a
    // frame and a title in its own colour, so they can be told apart at a glance.
    private static final int ACCENT_CARGO = 0xFFF0B050;
    private static final int ACCENT_PLAYER = 0xFF60D0F0;

    private void renderCargoPanel(GuiGraphicsExtractor guiGraphics) {
        renderInventoryPanel(guiGraphics, TEXTURE_PANEL_INV_MECH, cargoX, cargoY, cargoWidth, cargoHeight, tr("cargo"), ACCENT_CARGO);
    }

    private void renderPlayerInventoryPanel(GuiGraphicsExtractor guiGraphics) {
        renderInventoryPanel(guiGraphics, TEXTURE_PANEL_INV_PLAYER, playerInvX, playerInvY, playerInvWidth, playerInvHeight, tr("playerinventory"), ACCENT_PLAYER);
    }

    private void renderInventoryPanel(GuiGraphicsExtractor guiGraphics, Identifier texture, int x, int y, int width, int height, String title, int accent) {
        guiGraphics.fill(x - 1, y - 1, x + width + 1, y + height + 1, accent);
        renderBgTexture(texture, x, y, width, height, 1.0F, guiGraphics);
        guiGraphics.text(font, title, x + 18, y + 4, accent);
    }

    // =========================================================
    // Equip Panel
    // =========================================================

    /**
     * The left panel: one labelled slot per mech part, weapon mount (with its magazine next to it), extension, fuel
     * and repair kit. Items are put in and taken out like in any container; the slots themselves are the menu's.
     */
    private void renderEquipPanel(GuiGraphicsExtractor guiGraphics) {
        int x0 = leftPos + MechWorkbenchMenu.EQUIP_X - 3;
        int x1 = x0 + MechWorkbenchMenu.EQUIP_COL_WIDTH * 2 + 5;
        int y0 = topPos + MechWorkbenchMenu.EQUIP_PARTS_Y - 23;
        int y1 = topPos + MechWorkbenchMenu.EQUIP_SUPPLY_Y + 20;

        guiGraphics.fill(x0, y0, x1, y1, 0xD810161C);
        guiGraphics.outline(x0, y0, x1 - x0, y1 - y0, 0xFF5A7890);

        renderEquipHeader(guiGraphics, x0, x1, topPos + MechWorkbenchMenu.EQUIP_PARTS_Y - 20, tr("parts"));
        renderEquipHeader(guiGraphics, x0, x1, topPos + MechWorkbenchMenu.EQUIP_WEAPONS_Y - 20, tr("weapons"));
        renderEquipHeader(guiGraphics, x0, x1, topPos + MechWorkbenchMenu.EQUIP_SUPPLY_Y - 20, tr("supply"));

        ItemStack carried = menu.getCarried();

        for (int i = 0; i < EQUIP_SLOT_NAMES.length; i++) {
            Slot slot = menu.getSlot(i);
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            boolean locked = slot instanceof MechWorkbenchMenu.MechEquipSlot equipSlot && !equipSlot.isModifiable();

            guiGraphics.fill(x - 1, y - 1, x + 17, y + 17, locked ? 0xFF3C444C : 0xFF7896AE);
            guiGraphics.fill(x, y, x + 16, y + 16, locked ? 0xFF181C20 : 0xFF2E4254);

            if (!slot.hasItem()) {
                renderBgTexture(EQUIP_SLOT_ICONS[i], x, y, 16, 16, 0.7F, guiGraphics);
            }

            if (!carried.isEmpty() && slot.mayPlace(carried)) {
                renderSlotHighlight(guiGraphics, x, y);
            }

            // A magazine slot shares the label of the weapon it sits next to.
            if (!MechWorkbenchMenu.isMagazineSlot(i)) {
                guiGraphics.text(font, tr("slot." + EQUIP_SLOT_NAMES[i]), x - 1, y - 11, locked ? 0xFF8A949C : 0xFFD0E2F0, false);
            }
        }
    }

    private void renderEquipHeader(GuiGraphicsExtractor guiGraphics, int x0, int x1, int y, String title) {
        guiGraphics.text(font, title, x0 + 3, y, 0xFFFFD27A, false);
        guiGraphics.fill(x0 + 6 + font.width(title), y + 3, x1 - 3, y + 4, 0xFF5A7890);
    }

    private void renderCircuitInventoryPanel(GuiGraphicsExtractor guiGraphics) {
        if (circuitInvActive) {
            renderBgTexture(TEXTURE_PANEL_CIRCUIT, specsX, cargoY, 180, 132, 0.9F, guiGraphics);

            guiGraphics.text(
                    font,
                    tr("circuits"),
                    specsX + 18,
                    cargoY + 4,
                    0xFFFFFFFF
            );

            int offX = specsX + 22;
            int offY = cargoY + 3;
            int rowH = 19;

            guiGraphics.text(
                    font,
                    "- " + tr("circuit.balance"),
                    offX,
                    offY + rowH,
                    0xFFFFFFFF
            );

            guiGraphics.text(
                    font,
                    "- " + tr("circuit.offence"),
                    offX,
                    offY + rowH * 2,
                    0xFFFFFFFF
            );

            guiGraphics.text(
                    font,
                    "- " + tr("circuit.defence"),
                    offX,
                    offY + rowH * 3,
                    0xFFFFFFFF
            );

            guiGraphics.text(
                    font,
                    "- " + tr("circuit.mobility"),
                    offX,
                    offY + rowH * 4,
                    0xFFFFFFFF
            );

            guiGraphics.text(
                    font,
                    "- " + tr("circuit.energy"),
                    offX,
                    offY + rowH * 5,
                    0xFFFFFFFF
            );

            guiGraphics.text(
                    font,
                    "- " + tr("circuit.utility"),
                    offX,
                    offY + rowH * 6,
                    0xFFFFFFFF
            );
        }
    }

    private void renderSpecsPanel(
            GuiGraphicsExtractor guiGraphics) {

        renderBgTexture(TEXTURE_PANEL_SPEC, specsX, specsY, specsWidth, specsHeight, 0.85F, guiGraphics);

        guiGraphics.text(
                font,
                tr("specs"),
                specsX + 18,
                specsY + 4,
                0xFFFFFFFF
        );

        int offsetX = specsX + 4;
        int offsetY = specsY + 20;

        drawParams(0, offsetX, offsetY, "{text.pomkotsmechs.gui.mechworkbench.hp}",  (int)mech.getHealth() + "/" + mech.getDurability(), false, guiGraphics);
        drawParams(1, offsetX, offsetY, "{text.pomkotsmechs.gui.mechworkbench.energy}", String.format("%d", mech.getMaxEnergy()) + "/" + String.format("%.1f", mech.getEnergyChargePerTick()), false, guiGraphics);
        drawParams(2, offsetX, offsetY, "{text.pomkotsmechs.gui.mechworkbench.weight}", mech.getWeight() + "/" + mech.getMaxWeight(), mech.getWeight() > mech.getMaxWeight(), guiGraphics);
        drawParams(3, offsetX, offsetY, "{text.pomkotsmechs.gui.mechworkbench.speed}", String.format("%.1f", mech.getSpeedModifier()), false, guiGraphics);
        drawParams(4, offsetX, offsetY, "{text.pomkotsmechs.gui.mechworkbench.jump}", String.format("%.1f",mech.getJumpModifier()), false, guiGraphics);
        drawParams(5, offsetX, offsetY, "{text.pomkotsmechs.gui.mechworkbench.boost}", String.format("%.1f", mech.getSpeedModifierEvasion()), false, guiGraphics);

    }

    protected void drawParams(int row, int offX, int offY, String paramName, String paramValue, boolean alert, GuiGraphicsExtractor guiGraphics) {
        if (row > 2) {
            offX += specsWidth / 2 + 2;
        }

        int xoff1 = offX;
        int xoff2 = offX + specsWidth / 4;

        if (row <= 2) {
            xoff2 -= 16;
        }

        int yoff = offY;
        int color = alert ? 0xFFFF0000 : 0xFFFFFFFF;

        Component c = Utils.string2Component(paramName);

        guiGraphics.text(this.font, c.getString(), xoff1 + 1, yoff + 12 * (row % 3), color, false);
        guiGraphics.text(this.font, paramValue, xoff2 + 4, yoff + 12 * (row % 3), color, false);
    }

    // =========================================================
    // Mouse Click
    // =========================================================

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();


        if (!nameField.isMouseOver(
                mouseX,
                mouseY
        )) {
            nameField.setFocused(false);
        }
        // @TODO ROAD UI
//        if (menu.getMode() == MechWorkbenchMenu.MODE_VIEW) {
//            return super.mouseClicked(event, doubleClick);
//        }

        if (isDropdownOpen) {
            int px = colorPanelX();
            int py = colorPanelY();
            boolean onButton = textureColorButton.isMouseOver(mouseX, mouseY);

            if (mouseX >= px && mouseX < px + COLOR_PANEL_W && mouseY >= py && mouseY < py + COLOR_PANEL_H) {
                int preset = presetSwatchAt(mouseX, mouseY);
                if (preset >= 0) {
                    customRgb[0] = PRESET_SWATCHES[preset] >> 16 & 0xFF;
                    customRgb[1] = PRESET_SWATCHES[preset] >> 8 & 0xFF;
                    customRgb[2] = PRESET_SWATCHES[preset] & 0xFF;
                    selectedOption = tr("color." + options.get(preset));
                    textureColorButton.setMessage(Component.literal(selectedOption));
                    sendTextureColor2Server(preset);
                    return true;
                }

                int slider = colorSliderAt(mouseX, mouseY);
                if (slider >= 0) {
                    draggingColorSlider = slider;
                    updateColorSlider(mouseX, true);
                }
                return true;
            } else if (!onButton) {
                // click outside closes the panel
                isDropdownOpen = false;
            }
        }

        // =====================================================
        // Mech 3D Model
        // =====================================================

        // FIX(26.3): SDL input numbers the left button 1 (InputConstants.MOUSE_BUTTON_LEFT); 1.20.1 GLFW used 0.
        if (button == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT && !circuitInvActive) {
            if (mouseX >= modelAreaLeft()
                    && mouseX <= modelAreaRight()
                    && mouseY >= modelAreaTop()
                    && mouseY <= modelAreaBottom()) {

                draggingModel = true;

                lastMouseX = mouseX;
                lastMouseY = mouseY;

                return true;
            }
        }

        return super.mouseClicked(event, doubleClick);
    }


    @Override
    public boolean mouseDragged(
            MouseButtonEvent event,
            double dragX,
            double dragY
    ) {
        double mouseX = event.x();
        double mouseY = event.y();

        if (draggingColorSlider >= 0) {
            updateColorSlider(mouseX, false);
            return true;
        }

        if (draggingModel) {

            float dx = (float)(mouseX - lastMouseX);
            float dy = (float)(mouseY - lastMouseY);

            modelYaw -= dx * 1.2f;

            modelPitch -= dy * 0.7f;

            modelPitch = Mth.clamp(
                    modelPitch,
                    -40f,
                    40f
            );

            lastMouseX = mouseX;
            lastMouseY = mouseY;

            return true;
        }

        return super.mouseDragged(
                event,
                dragX,
                dragY
        );
    }

    @Override
    public boolean mouseReleased(
            MouseButtonEvent event
    ) {

        draggingModel = false;

        if (draggingColorSlider >= 0) {
            draggingColorSlider = -1;
            sendCustomColor();
        }

        return super.mouseReleased(
                event
        );
    }


    private void renderMech3DModel(GuiGraphicsExtractor guiGraphics) {
        if (this.mech != null) {
            int centerX =
                    modelAreaLeft()
                            + modelAreaWidth / 2;

            int centerY =
                    modelAreaTop()
                            + modelAreaHeight;

            this.mech.setShowCustomHealthBar(false);
            renderEntityInInventoryRotation(
                    guiGraphics,
                    centerX,
                    centerY,
                    modelScale,
                    modelYaw,
                    modelPitch,
                    this.mech
            );
            this.mech.setShowCustomHealthBar(true);
        }
    }

    public static void renderEntityInInventoryRotation(
            GuiGraphicsExtractor guiGraphics,
            int x,
            int y,
            int scale,
            float yaw,
            float pitch,
            LivingEntity entity
    ) {

        Quaternionf baseRot =
                new Quaternionf()
                        .rotateZ((float)Math.PI);

        Quaternionf pitchRot =
                new Quaternionf()
                        .rotateX(pitch * 0.017453292F);

        baseRot.mul(pitchRot);

        float bodyRot = entity.yBodyRot;
        float yRot = entity.getYRot();
        float xRot = entity.getXRot();
        float headRotO = entity.yHeadRotO;
        float headRot = entity.yHeadRot;

        entity.yBodyRot = 180.0F + yaw;
        entity.setYRot(180.0F + yaw);
        entity.setXRot(-pitch);

        entity.yHeadRot = entity.getYRot();
        entity.yHeadRotO = entity.getYRot();

        renderEntityInInventory(
                guiGraphics,
                x,
                y,
                scale,
                baseRot,
                null,
                entity
        );

        entity.yBodyRot = bodyRot;
        entity.setYRot(yRot);
        entity.setXRot(xRot);
        entity.yHeadRotO = headRotO;
        entity.yHeadRot = headRot;
    }

    // PORT-NOTE(26.3): the entity is drawn through the vanilla entity picture-in-picture renderer (g.entity), which sets
    // the inventory entity lighting itself. The render state is extracted right away (partial tick 1, as before), so the
    // caller's temporary rotations and health bar flag still apply. 1.20.1 did not clip the model, so the picture covers
    // the whole screen with the entity origin at (i, j); the shadow is cleared as setRenderShadow(false) did.
    public static void renderEntityInInventory(GuiGraphicsExtractor guiGraphics, int i, int j, int k, Quaternionf quaternionf, @Nullable Quaternionf quaternionf2, LivingEntity livingEntity) {
        EntityRenderDispatcher entityRenderDispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        EntityRenderState renderState = entityRenderDispatcher.getRenderer(livingEntity).createRenderState(livingEntity, 1.0F);
        renderState.shadowPieces.clear();

        Vector2f origin = guiGraphics.pose().transformPosition(new Vector2f(i, j));
        int x1 = guiGraphics.guiWidth();
        int y1 = guiGraphics.guiHeight();
        Vector3f translation = new Vector3f(
                (origin.x - x1 / 2.0F) / k,
                (origin.y - y1 / 2.0F) / k,
                0.0F
        );

        guiGraphics.entity(renderState, k, translation, quaternionf, quaternionf2, 0, 0, x1, y1);
    }

    private int modelAreaLeft() {
        return leftPos + modelAreaX;
    }

    private int modelAreaTop() {
        return topPos + modelAreaY;
    }

    private int modelAreaRight() {
        return modelAreaLeft() + modelAreaWidth;
    }

    private int modelAreaBottom() {
        return modelAreaTop() + modelAreaHeight;
    }

    private int colorPanelX() {
        return this.leftPos + DROPDOWN_OFFSET_X + DROPDOWN_WIDTH - COLOR_PANEL_W;
    }

    private int colorPanelY() {
        return this.topPos + DROPDOWN_OFFSET_Y + DROPDOWN_HEIGHT + 1;
    }

    private int customRgbValue() {
        return customRgb[0] << 16 | customRgb[1] << 8 | customRgb[2];
    }

    /** Starts the sliders from the mech's current paint. */
    private void syncColorPanelFromMech() {
        if (mech == null) {
            return;
        }
        int color = mech.getTextureColor();
        int rgb;
        if (BasePartsItemModel.isCustomColor(color)) {
            rgb = color & 0xFFFFFF;
        } else if (color >= 0 && color < PRESET_SWATCHES.length) {
            rgb = PRESET_SWATCHES[color];
        } else {
            return;
        }
        customRgb[0] = rgb >> 16 & 0xFF;
        customRgb[1] = rgb >> 8 & 0xFF;
        customRgb[2] = rgb & 0xFF;
    }

    private int presetSwatchAt(double mouseX, double mouseY) {
        int y = colorPanelY() + 4;
        if (mouseY < y || mouseY >= y + COLOR_SWATCH) {
            return -1;
        }
        for (int i = 0; i < PRESET_SWATCHES.length; i++) {
            int x = colorPanelX() + 4 + i * (COLOR_SWATCH + 2);
            if (mouseX >= x && mouseX < x + COLOR_SWATCH) {
                return i;
            }
        }
        return -1;
    }

    private int colorSliderAt(double mouseX, double mouseY) {
        int x = colorPanelX() + COLOR_SLIDER_X;
        if (mouseX < x - 2 || mouseX > x + COLOR_SLIDER_W + 2) {
            return -1;
        }
        for (int i = 0; i < 3; i++) {
            int y = colorPanelY() + COLOR_SLIDER_Y + i * COLOR_SLIDER_STEP;
            if (mouseY >= y - 1 && mouseY < y + 9) {
                return i;
            }
        }
        return -1;
    }

    private void updateColorSlider(double mouseX, boolean force) {
        double t = (mouseX - (colorPanelX() + COLOR_SLIDER_X)) / (double) COLOR_SLIDER_W;
        customRgb[draggingColorSlider] = Mth.clamp((int) Math.round(t * 255.0D), 0, 255);

        // live preview on the model while dragging, without sending a packet for every pixel
        long now = System.currentTimeMillis();
        if (force || now - lastColorSendMs >= 80L) {
            sendCustomColor();
        }
    }

    private void sendCustomColor() {
        lastColorSendMs = System.currentTimeMillis();
        selectedOption = String.format("#%06X", customRgbValue());
        textureColorButton.setMessage(Component.literal(selectedOption));
        sendTextureColor2Server(BasePartsItemModel.customColor(customRgbValue()));
    }

    private void renderColorPanel(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        int px = colorPanelX();
        int py = colorPanelY();

        g.fill(px - 1, py - 1, px + COLOR_PANEL_W + 1, py + COLOR_PANEL_H + 1, 0xFF5A6068);
        g.fill(px, py, px + COLOR_PANEL_W, py + COLOR_PANEL_H, 0xF0101418);

        // presets (these keep their own texture sets, e.g. the rusty one)
        int current = mech != null ? mech.getTextureColor() : -1;
        for (int i = 0; i < PRESET_SWATCHES.length; i++) {
            int x = px + 4 + i * (COLOR_SWATCH + 2);
            int y = py + 4;
            boolean hovered = presetSwatchAt(mouseX, mouseY) == i;
            if (i == current || hovered) {
                g.fill(x - 1, y - 1, x + COLOR_SWATCH + 1, y + COLOR_SWATCH + 1, i == current ? 0xFFFFFFFF : 0xFFAAAAAA);
            }
            g.fill(x, y, x + COLOR_SWATCH, y + COLOR_SWATCH, 0xFF000000 | PRESET_SWATCHES[i]);
        }

        // R / G / B sliders
        String[] labels = {"R", "G", "B"};
        int[] labelColors = {0xFFFF6A5E, 0xFF6BE07A, 0xFF6AA8FF};
        for (int i = 0; i < 3; i++) {
            int x = px + COLOR_SLIDER_X;
            int y = py + COLOR_SLIDER_Y + i * COLOR_SLIDER_STEP;
            g.text(this.font, labels[i], px + 4, y, labelColors[i], false);

            // gradient of what this channel would give with the other two kept
            for (int s = 0; s < COLOR_SLIDER_W; s++) {
                int v = s * 255 / (COLOR_SLIDER_W - 1);
                int r = i == 0 ? v : customRgb[0];
                int gr = i == 1 ? v : customRgb[1];
                int b = i == 2 ? v : customRgb[2];
                g.fill(x + s, y + 1, x + s + 1, y + 7, 0xFF000000 | r << 16 | gr << 8 | b);
            }
            int knob = x + customRgb[i] * (COLOR_SLIDER_W - 1) / 255;
            g.fill(knob - 1, y - 1, knob + 2, y + 9, 0xFF000000);
            g.fill(knob, y, knob + 1, y + 8, 0xFFFFFFFF);

            g.text(this.font, String.valueOf(customRgb[i]), x + COLOR_SLIDER_W + 5, y, 0xFFFFFFFF, false);
        }

        // result
        int ry = py + COLOR_SLIDER_Y + 3 * COLOR_SLIDER_STEP + 2;
        g.fill(px + 4, ry - 1, px + 24, ry + 11, 0xFFFFFFFF);
        g.fill(px + 5, ry, px + 23, ry + 10, 0xFF000000 | customRgbValue());
        g.text(this.font, String.format("#%06X", customRgbValue()), px + 30, ry + 1, 0xFFFFFFFF, false);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor guiGraphics, int i, int j) {
    }



    private void sendTextureColor2Server(int color) {
        if (mech != null) {
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            buf.writeUUID(mech.getUUID());
            buf.writeInt(color);
            NetworkManager.sendToServer(PomkotsMechs.id(PomkotsMechs.PACKET_CHANGE_TEXTURE), buf);
        }
    }

    private void sendMechOperationAction(String message) {
        if (mech != null) {
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            buf.writeUUID(mech.getUUID());
            NetworkManager.sendToServer(PomkotsMechs.id(message), buf);
        }
    }

    private void sendMechName(String mechName) {
        if (mech != null) {
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            buf.writeUUID(mech.getUUID());
            buf.writeUtf(mechName);

            NetworkManager.sendToServer(PomkotsMechs.id(PomkotsMechs.PACKET_CHANGE_CUSTOM_NAME), buf);
        }
    }




//    @Override
//    public boolean keyPressed(
//            int keyCode,
//            int scanCode,
//            int modifiers
//    ) {
//        if (nameField.isFocused()) {
//            return true;
//        }
//
//        return super.keyPressed(
//                keyCode,
//                scanCode,
//                modifiers
//        );
//    }

    @Override
    public boolean keyPressed(
            KeyEvent event
    ) {
        if (nameField.isFocused()) {
            if (event.isEscape()) {
                nameField.setFocused(false);
                return true;
            }

            if (nameField.keyPressed(
                    event
            )) {
                return true;
            }

            if (minecraft.options.keyInventory.matches(
                    event
            )) {
                return true;
            }
        }

        return super.keyPressed(
                event
        );
    }

    @Override
    public boolean charTyped(
            CharacterEvent event
    ) {
        if (nameField.isFocused()
                && nameField.charTyped(
                event
        )) {

            return true;
        }

        return super.charTyped(
                event
        );
    }
}
