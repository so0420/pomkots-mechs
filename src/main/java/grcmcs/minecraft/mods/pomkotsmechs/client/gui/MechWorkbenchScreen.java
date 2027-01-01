package grcmcs.minecraft.mods.pomkotsmechs.client.gui;

import grcmcs.minecraft.mods.pomkotsmechs.platform.NetworkManager;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.BasePartsItemModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.MechMaintenance;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.Pmvc01Entity;
import grcmcs.minecraft.mods.pomkotsmechs.items.circuits.CircuitItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.circuits.CircuitItemStackHelper;
import grcmcs.minecraft.mods.pomkotsmechs.items.circuits.core.CircuitPrefix;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.BasePartsItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.BossPartsItem;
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

    // =========================================================
    // Component Settings
    // =========================================================

    private static final int GUI_WIDTH = 480;
    private static final int GUI_HEIGHT = 270;

    private static final int BODY_TOP = MechWorkbenchMenu.BODY_TOP;
    private static final int BODY_BOTTOM = MechWorkbenchMenu.BODY_BOTTOM;
    private static final int GAP = MechWorkbenchMenu.GAP;
    private static final int HEADER = MechWorkbenchMenu.HEADER;
    private static final int LEFT_X = MechWorkbenchMenu.LEFT_X;
    private static final int LEFT_W = MechWorkbenchMenu.LEFT_W;
    private static final int MID_X = MechWorkbenchMenu.MID_X;
    private static final int MID_W = MechWorkbenchMenu.MID_W;
    private static final int RIGHT_X = MechWorkbenchMenu.RIGHT_X;
    private static final int RIGHT_W = MechWorkbenchMenu.RIGHT_W;

    private static final int TOP_BAR_Y = 7;
    private static final int TOP_BAR_H = 16;
    private static final int HALF_BUTTON_W = (RIGHT_W - GAP) / 2;
    private static final int BUTTON_H = 20;

    private static final int CIRCUIT_BUTTON_H = 16;
    private static final int SPEC_ROW_H = 10;
    private static final int SPECS_H = HEADER + 3 + 6 * SPEC_ROW_H + 3 + CIRCUIT_BUTTON_H + 3;
    private static final int SPECS_Y = BODY_BOTTOM - SPECS_H;
    /** The mech preview, and the circuits in its place, take what the specs leave of the middle column. */
    private static final int VIEW_H = SPECS_Y - GAP - BODY_TOP;

    private static final int PANEL_FILL = 0xE6111920;
    private static final int PANEL_EDGE = 0xFF3E5468;
    private static final int HEADER_FILL = 0xFF1D2B38;
    private static final int TEXT_LABEL = 0xFF9FB4C4;
    private static final int TEXT_DIM = 0xFF66757F;
    private static final int TEXT_VALUE = 0xFFFFFFFF;
    private static final int ACCENT_EQUIP = 0xFFFFD27A;
    // The cargo and the player inventory are look-alike grids one above the other: their titles differ in colour.
    private static final int ACCENT_CARGO = 0xFFF0B050;
    private static final int ACCENT_PLAYER = 0xFF60D0F0;
    private static final int ACCENT_SPECS = 0xFFB8E0A0;

    private float modelYaw = -20f;
    private float modelPitch = -10f;

    private boolean draggingModel = false;

    private double lastMouseX;
    private double lastMouseY;

    private static final int MODEL_SCALE = 16;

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
    private Button blockDestructionButton;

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

        int nameW = 84;
        nameField = new EditBox(font, leftPos + MID_X, topPos + TOP_BAR_Y, nameW, TOP_BAR_H, Component.translatable(LANG + "name"));
        nameField.setMaxLength(32);
        addRenderableWidget(nameField);

        renameButton = addRenderableWidget(new FlatButton(leftPos + MID_X + nameW + GAP, topPos + TOP_BAR_Y, MID_W - nameW - GAP, TOP_BAR_H,
                Component.translatable(LANG + "rename"),
                btn -> sendMechName(nameField.getValue())));

        generateCardButton = addRenderableWidget(new FlatButton(leftPos + RIGHT_X, topPos + TOP_BAR_Y, HALF_BUTTON_W, TOP_BAR_H,
                Component.translatable(LANG + "getcard"),
                btn -> sendMechOperationAction(PomkotsMechs.PACKET_SECURITY_GENCARD)));

        textureColorButton = addRenderableWidget(new FlatButton(leftPos + RIGHT_X + HALF_BUTTON_W + GAP, topPos + TOP_BAR_Y,
                HALF_BUTTON_W, TOP_BAR_H, Component.literal(selectedOption),
                btn -> {
                    isDropdownOpen = !isDropdownOpen;
                    if (isDropdownOpen) {
                        syncColorPanelFromMech();
                    }
                }));

        circuitButton = addRenderableWidget(new FlatButton(leftPos + MID_X + 4, topPos + BODY_BOTTOM - 4 - CIRCUIT_BUTTON_H,
                MID_W - 8, CIRCUIT_BUTTON_H, Component.translatable(LANG + "circuit"),
                btn -> {
                    circuitInvActive = !circuitInvActive;
                    menu.setActivationForCircuitSlots(circuitInvActive);
                }));

        int lowerButtonY = BODY_BOTTOM - BUTTON_H;
        int upperButtonY = lowerButtonY - GAP - BUTTON_H;

        repairMechButton = addRenderableWidget(new FlatButton(leftPos + RIGHT_X, topPos + upperButtonY, HALF_BUTTON_W, BUTTON_H,
                Component.translatable(LANG + "repair"),
                btn -> sendMechOperationAction(PomkotsMechs.PACKET_REPAIR_MECH)));

        autoSupply = addRenderableWidget(new FlatButton(leftPos + RIGHT_X + HALF_BUTTON_W + GAP, topPos + upperButtonY, HALF_BUTTON_W, BUTTON_H,
                Component.translatable(LANG + "autosupply"),
                btn -> sendMechOperationAction(PomkotsMechs.PACKET_AUTO_SUPPLY)));

        blockDestructionButton = addRenderableWidget(new FlatButton(leftPos + RIGHT_X, topPos + lowerButtonY, RIGHT_W, BUTTON_H,
                Component.empty(),
                btn -> sendMechOperationAction(PomkotsMechs.PACKET_TOGGLE_BLOCK_DESTRUCTION)));

        this.circuitInvActive = false;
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
            blockDestructionButton.setMessage(Component.translatable(
                    LANG + (this.mech.isBlockDestructionEnabled() ? "blockdestruction.on" : "blockdestruction.off")));
            // the cockpit's supply only moves what is on board, whatever the workbench is doing
            boolean workbench = menu.getMode() == MechWorkbenchMenu.MODE_ASSEMBLE;
            updateJobButton(repairMechButton, "repair", workbench ? this.mech.getRepairEndTime() : 0);
            updateJobButton(autoSupply, "autosupply", workbench ? this.mech.getSupplyEndTime() : 0);
        }

        if (menu.getMode() == MechWorkbenchMenu.MODE_VIEW) {
            renameButton.visible = false;
            generateCardButton.visible = false;
            repairMechButton.visible = false;
            textureColorButton.visible = false;
            nameField.active = false;
            nameField.visible = false;
            autoSupply.setX(leftPos + RIGHT_X);
            autoSupply.setWidth(RIGHT_W);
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

        } else {
            title = tr("title.assemble");
        }

        guiGraphics.fill(leftPos + LEFT_X, topPos + TOP_BAR_Y, leftPos + LEFT_X + 2, topPos + TOP_BAR_Y + TOP_BAR_H, ACCENT_EQUIP);
        GuiText.left(guiGraphics, font, title, leftPos + LEFT_X + 7, topPos + TOP_BAR_Y + 4, LEFT_W - 7, TEXT_VALUE);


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

        renderSpecsPanel(guiGraphics);
        // The button sits on the specs panel, which was just drawn over it.
        circuitButton.extractRenderState(guiGraphics, mouseX, mouseY, partialTick);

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

        // The preview frame goes first: long weapons may reach out of it, and then pass under the other panels.
        renderPanel(guiGraphics, MID_X, BODY_TOP, MID_W, VIEW_H);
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
        renderCircuitSlotHighlights(guiGraphics);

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

    /** Panel in GUI coordinates. */
    private void renderPanel(GuiGraphicsExtractor g, int x, int y, int width, int height) {
        g.fill(leftPos + x, topPos + y, leftPos + x + width, topPos + y + height, PANEL_FILL);
        g.outline(leftPos + x, topPos + y, width, height, PANEL_EDGE);
    }

    /** Title strip of a panel or of a section within one. */
    private void renderHeader(GuiGraphicsExtractor g, int x, int y, int width, String title, int accent) {
        int sx = leftPos + x;
        int sy = topPos + y;
        g.fill(sx + 1, sy + 1, sx + width - 1, sy + HEADER, HEADER_FILL);
        g.fill(sx + 1, sy + 1, sx + 3, sy + HEADER, accent);
        GuiText.left(g, font, title, sx + 7, sy + 2, width - 12, accent);
    }

    private void renderSlotFrame(GuiGraphicsExtractor g, int x, int y, boolean locked) {
        g.fill(x - 1, y - 1, x + 17, y + 17, locked ? 0xFF2C353D : 0xFF4E6880);
        g.fill(x, y, x + 16, y + 16, locked ? 0xFF14191E : 0xFF22303D);
    }

    private void renderCargoPanel(GuiGraphicsExtractor guiGraphics) {
        renderInventoryPanel(guiGraphics, MechWorkbenchMenu.CARGO_Y, 4 * 18, tr("cargo"), ACCENT_CARGO, 18);
    }

    private void renderPlayerInventoryPanel(GuiGraphicsExtractor guiGraphics) {
        renderInventoryPanel(guiGraphics, MechWorkbenchMenu.PLAYER_Y, 4 * 18 + 3, tr("playerinventory"), ACCENT_PLAYER, 54);
    }

    /** Panel around the 36 slots from the given one on; slotsY is where the slot frames start. */
    private void renderInventoryPanel(GuiGraphicsExtractor g, int slotsY, int slotsHeight, String title, int accent, int firstSlot) {
        int y = slotsY - 3 - HEADER;
        renderPanel(g, RIGHT_X, y, RIGHT_W, HEADER + 3 + slotsHeight + 3);
        renderHeader(g, RIGHT_X, y, RIGHT_W, title, accent);
        for (int i = firstSlot; i < firstSlot + 36; i++) {
            Slot slot = menu.getSlot(i);
            renderSlotFrame(g, leftPos + slot.x, topPos + slot.y, false);
        }
    }

    // =========================================================
    // Equip Panel
    // =========================================================

    /**
     * The left panel: one labelled slot per mech part, weapon mount (with its magazine next to it and the weapon's
     * name), extension, fuel and repair kit. The slots themselves are the menu's.
     */
    private void renderEquipPanel(GuiGraphicsExtractor guiGraphics) {
        renderPanel(guiGraphics, LEFT_X, BODY_TOP, LEFT_W, BODY_BOTTOM - BODY_TOP);
        renderHeader(guiGraphics, LEFT_X, MechWorkbenchMenu.EQUIP_PARTS_Y - HEADER - 3, LEFT_W, tr("parts"), ACCENT_EQUIP);
        renderHeader(guiGraphics, LEFT_X, MechWorkbenchMenu.EQUIP_WEAPONS_Y - HEADER - 3, LEFT_W, tr("weapons"), ACCENT_EQUIP);
        renderHeader(guiGraphics, LEFT_X, MechWorkbenchMenu.EQUIP_SUPPLY_Y - HEADER - 3, LEFT_W, tr("supply"), ACCENT_EQUIP);

        ItemStack carried = menu.getCarried();

        for (int i = 0; i < EQUIP_SLOT_NAMES.length; i++) {
            Slot slot = menu.getSlot(i);
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            boolean locked = slot instanceof MechWorkbenchMenu.MechEquipSlot equipSlot && !equipSlot.isModifiable();

            renderSlotFrame(guiGraphics, x, y, locked);
            if (!slot.hasItem()) {
                GuiTextures.renderBgTexture(EQUIP_SLOT_ICONS[i], x, y, 16, 16, 0.7F, guiGraphics);
            }
            if (!carried.isEmpty() && slot.mayPlace(carried)) {
                renderSlotHighlight(guiGraphics, x, y);
            }

            String label = tr("slot." + EQUIP_SLOT_NAMES[i]);
            if (MechWorkbenchMenu.isWeaponSlot(i)) {
                int textX = x + 38;
                int room = leftPos + LEFT_X + LEFT_W - 4 - textX;
                GuiText.left(guiGraphics, font, label, textX, y, room, TEXT_LABEL);
                GuiText.left(guiGraphics, font, slot.hasItem() ? shortName(slot.getItem()) : "-", textX, y + 9, room,
                        slot.hasItem() ? TEXT_VALUE : TEXT_DIM);
            } else if (!MechWorkbenchMenu.isMagazineSlot(i)) {
                // A magazine slot shares the row of the weapon it sits next to.
                GuiText.left(guiGraphics, font, label, x + 20, y + 4, MechWorkbenchMenu.EQUIP_COL_WIDTH - 23,
                        slot.hasItem() ? TEXT_VALUE : TEXT_LABEL);
            }
        }
    }

    /** Item name without the "(shoulder weapon)" kind of remark, which the slot already tells. */
    private static String shortName(ItemStack stack) {
        String name = stack.getHoverName().getString();
        int remark = Math.max(name.indexOf(" ("), name.indexOf("（"));
        return remark > 0 ? name.substring(0, remark) : name;
    }

    private void renderCircuitInventoryPanel(GuiGraphicsExtractor guiGraphics) {
        if (!circuitInvActive) {
            return;
        }
        renderHeader(guiGraphics, MID_X, BODY_TOP, MID_W, tr("circuits"), ACCENT_SPECS);
        String[] rows = {"balance", "offence", "defence", "mobility", "energy", "utility"};
        for (int row = 0; row < rows.length; row++) {
            GuiText.left(guiGraphics, font, tr("circuit." + rows[row]), leftPos + MID_X + 6,
                    topPos + MechWorkbenchMenu.CIRCUIT_Y + 5 + row * MechWorkbenchMenu.CIRCUIT_ROW_HEIGHT,
                    MechWorkbenchMenu.CIRCUIT_X - MID_X - 9, TEXT_LABEL);
        }
        for (Slot slot : menu.slots) {
            if (slot instanceof MechWorkbenchMenu.MechCircuitSlot circuitSlot) {
                renderSlotFrame(guiGraphics, leftPos + slot.x, topPos + slot.y, circuitSlot.isDisablePlace());
            }
        }
    }

    private void renderSpecsPanel(GuiGraphicsExtractor guiGraphics) {
        renderPanel(guiGraphics, MID_X, SPECS_Y, MID_W, SPECS_H);
        renderHeader(guiGraphics, MID_X, SPECS_Y, MID_W, tr("specs"), ACCENT_SPECS);

        boolean overweight = mech.getWeight() > mech.getMaxWeight();
        drawSpec(guiGraphics, 0, "hp", (int) mech.getHealth() + " / " + mech.getDurability(),
                mech.getHealth() / Math.max(1, mech.getDurability()), 0xFF2F6B46, false);
        drawSpec(guiGraphics, 1, "weight", mech.getWeight() + " / " + mech.getMaxWeight(),
                mech.getWeight() / (float) Math.max(1, mech.getMaxWeight()), overweight ? 0xFF7A2A24 : 0xFF6B5A2C, overweight);
        drawSpec(guiGraphics, 2, "energy", mech.getMaxEnergy() + " (+" + String.format("%.1f", mech.getEnergyChargePerTick()) + ")", 0, 0, false);
        drawSpec(guiGraphics, 3, "speed", String.format("%.1f", mech.getSpeedModifier()), 0, 0, false);
        drawSpec(guiGraphics, 4, "jump", String.format("%.1f", mech.getJumpModifier()), 0, 0, false);
        drawSpec(guiGraphics, 5, "boost", String.format("%.1f", mech.getSpeedModifierEvasion()), 0, 0, false);
    }

    /** One line of the specs: name on the left, value on the right, over a bar for values that have a maximum. */
    private void drawSpec(GuiGraphicsExtractor g, int row, String key, String value, float ratio, int barColor, boolean alert) {
        int x0 = leftPos + MID_X + 4;
        int x1 = leftPos + MID_X + MID_W - 4;
        int y = topPos + SPECS_Y + HEADER + 3 + row * SPEC_ROW_H;
        g.fill(x0, y, x1, y + SPEC_ROW_H - 1, 0xFF18232D);
        g.fill(x0, y, x0 + Math.round((x1 - x0) * Mth.clamp(ratio, 0, 1)), y + SPEC_ROW_H - 1, barColor);
        GuiText.left(g, font, tr(key), x0 + 3, y + 1, 48, TEXT_LABEL);
        GuiText.right(g, font, value, x1 - 2, y + 1, x1 - x0 - 54, alert ? 0xFFFF6A5E : TEXT_VALUE);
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
                            + MID_W / 2;

            int centerY =
                    modelAreaTop()
                            + VIEW_H - 14;

            this.mech.setShowCustomHealthBar(false);
            renderEntityInInventoryRotation(
                    guiGraphics,
                    centerX,
                    centerY,
                    // the spread wings of the jet torso need more room
                    mech.getBodyParts().getItem() instanceof BossPartsItem.Body body && body.isJet() ? MODEL_SCALE - 3 : MODEL_SCALE,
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
        return leftPos + MID_X;
    }

    private int modelAreaTop() {
        return topPos + BODY_TOP;
    }

    private int modelAreaRight() {
        return modelAreaLeft() + MID_W;
    }

    private int modelAreaBottom() {
        return modelAreaTop() + VIEW_H;
    }

    private int colorPanelX() {
        return this.leftPos + RIGHT_X + RIGHT_W - COLOR_PANEL_W;
    }

    private int colorPanelY() {
        return this.topPos + TOP_BAR_Y + TOP_BAR_H + 1;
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

    /** Shows the progress of a running job on the button that started it. */
    private void updateJobButton(Button button, String name, long endTime) {
        float elapsed = this.mech.getJobElapsed(endTime, 0);
        Component label = Component.translatable(LANG + name);
        button.active = elapsed < 0;
        button.setMessage(elapsed < 0 ? label
                : label.copy().append(String.format(" %d%%", (int) (100 * elapsed / MechMaintenance.JOB_TICKS))));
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
