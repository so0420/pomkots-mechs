package grcmcs.minecraft.mods.pomkotsmechs.client.gui;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.block.MechWorkbenchBlockEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.Pmvc01Entity;
import grcmcs.minecraft.mods.pomkotsmechs.items.RepairKitItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.circuits.CircuitItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.circuits.CircuitItemStackHelper;
import grcmcs.minecraft.mods.pomkotsmechs.items.circuits.core.CircuitPrefix;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.BasePartsItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.extension.BuilderUnitItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.extension.FlightUnitItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.extension.GliderUnitItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.extension.HoverUnitItem;
import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.Vec2;

import java.util.function.Predicate;

public class MechWorkbenchMenu extends AbstractContainerMenu {
    public static short MODE_VIEW = 0;
    public static short MODE_ASSEMBLE = 1;

    private static final int MECH_START = 18;
    private static final int  MECH_END = 54;

    private static final int  PLAYER_START = 54;
    private static final int  PLAYER_END = 90;

    private static final int EQUIP_START = 0;
    private static final int EQUIP_END = 18;

    // Layout, relative to the GUI origin (480 x 270). MechWorkbenchScreen draws its panels from the same numbers: three
    // columns between BODY_TOP and BODY_BOTTOM with GAP between them. Slot positions are those of the 18 px frames.
    public static final int BODY_TOP = 28;
    public static final int BODY_BOTTOM = 264;
    public static final int GAP = 4;
    public static final int HEADER = 12;
    public static final int LEFT_X = 6;
    public static final int LEFT_W = 152;
    public static final int MID_X = LEFT_X + LEFT_W + GAP;
    public static final int MID_W = 136;
    public static final int RIGHT_X = MID_X + MID_W + GAP;
    public static final int RIGHT_W = 172;

    // Equip panel: two columns of parts, then one row per weapon with its magazine, the extensions, and the supplies.
    public static final int EQUIP_X = LEFT_X + 5;
    public static final int EQUIP_COL_WIDTH = 73;
    public static final int EQUIP_ROW_HEIGHT = 21;
    public static final int EQUIP_PARTS_Y = BODY_TOP + HEADER + 3;
    public static final int EQUIP_WEAPONS_Y = EQUIP_PARTS_Y + 3 * EQUIP_ROW_HEIGHT + HEADER + 4;
    public static final int EQUIP_SUPPLY_Y = EQUIP_WEAPONS_Y + 5 * EQUIP_ROW_HEIGHT + HEADER + 4;

    public static final int CARGO_Y = BODY_TOP + HEADER + 3;
    public static final int PLAYER_Y = CARGO_Y + 4 * 18 + 3 + GAP + HEADER + 3;
    public static final int HOTBAR_Y = PLAYER_Y + 3 * 18 + 3;
    public static final int INVENTORY_X = RIGHT_X + 5;

    public static final int CIRCUIT_X = MID_X + MID_W - 5 - 3 * 18;
    public static final int CIRCUIT_Y = BODY_TOP + HEADER + 4;
    public static final int CIRCUIT_ROW_HEIGHT = 19;

    private static final int CIRCUIT_START = 90;
    private static final int  CIRCUIT_END = 108;

    private ShortDataSlot entityId = new ShortDataSlot();
    private ShortDataSlot textureColor = new ShortDataSlot();
    private ShortDataSlot menuMode = new ShortDataSlot();
    private final DataSlot inventoryRevision = DataSlot.standalone();
    private final DataSlot armWeaponRackEnabled = DataSlot.standalone();

    private MechWorkbenchBlockEntity accessor = null;
    /** The workbench finds mechs up to 10 blocks away from it. */
    private static final double MAX_PLAYER_DISTANCE_SQR = 20.0D * 20.0D;
    private static final double MAX_WORKBENCH_DISTANCE_SQR = 16.0D * 16.0D;
    private boolean openedFromDatapad = false;

    private Pmvc01Entity mech;

    public MechWorkbenchMenu(int id, Inventory playerInventory) {
        this(id, playerInventory, new SimpleContainer(Pmvc01Entity.CONTAINER_SIZE), null, 0, null);
    }

    public MechWorkbenchMenu(int id, Inventory playerInventory, Container mechInventory, Pmvc01Entity mech, int mode, MechWorkbenchBlockEntity consoleAccessor) {
        this(id, playerInventory, mechInventory, mech, mode, consoleAccessor, false);
    }

    public MechWorkbenchMenu(int id, Inventory playerInventory, Container mechInventory, Pmvc01Entity mech, int mode, MechWorkbenchBlockEntity consoleAccessor, boolean openedFromDataPad) {
        super(PomkotsMechs.MECH_WORKBENCH_GUI.get(), id);

        this.entityId = (ShortDataSlot)this.addDataSlot(entityId);
        this.textureColor = (ShortDataSlot)this.addDataSlot(textureColor);
        this.menuMode = (ShortDataSlot)this.addDataSlot(menuMode);
        this.openedFromDatapad = openedFromDataPad;

        this.addDataSlot(inventoryRevision);
        this.addDataSlot(armWeaponRackEnabled);

        addEquipSlot(0, mechInventory, item -> item instanceof BasePartsItem.Head, false, true);
        addEquipSlot(1, mechInventory, item -> item instanceof BasePartsItem.Body, false, true);
        addEquipSlot(2, mechInventory, item -> item instanceof BasePartsItem.Arm, false, true);
        addEquipSlot(3, mechInventory, item -> item instanceof BasePartsItem.Legs, false, true);
        addEquipSlot(4, mechInventory, item -> item instanceof BasePartsItem.Generator, false, true);
        addEquipSlot(5, mechInventory, item -> item instanceof BasePartsItem.Booster, false, true);
        addEquipSlot(6, mechInventory, item -> item instanceof BasePartsItem.WeaponArm, false, true);
        addEquipSlot(7, mechInventory, item -> item instanceof BasePartsItem.WeaponArm, false, true);
        addEquipSlot(8, mechInventory, item -> item instanceof BasePartsItem.WeaponShoulder
                || (isArmWeaponRackEnabled() && item instanceof BasePartsItem.WeaponArm), false, true);
        addEquipSlot(9, mechInventory, item -> item instanceof BasePartsItem.WeaponShoulder
                || (isArmWeaponRackEnabled() && item instanceof BasePartsItem.WeaponArm), false, true);
        addEquipSlot(10, mechInventory,
                item -> item instanceof BasePartsItem.Extension
                        && areExtensionUnitsCompatible(item, mechInventory.getItem(11).getItem()), false, true);
        addEquipSlot(11, mechInventory,
                item -> item instanceof BasePartsItem.Extension
                        && areExtensionUnitsCompatible(item, mechInventory.getItem(10).getItem()), false, true);

        addEquipSlot(12, mechInventory, item -> item instanceof BasePartsItem.Magazine, true, false);
        addEquipSlot(13, mechInventory, item -> item instanceof BasePartsItem.Magazine, true, false);
        addEquipSlot(14, mechInventory, item -> item instanceof BasePartsItem.Magazine, true, false);
        addEquipSlot(15, mechInventory, item -> item instanceof BasePartsItem.Magazine, true, false);
        addEquipSlot(16, mechInventory, item -> item instanceof BasePartsItem.Fuel, true, false);
        addEquipSlot(17, mechInventory, item -> item instanceof RepairKitItem, false, false);

        int offsetX;
        int offsetY;

        offsetX = INVENTORY_X + 1;
        offsetY = CARGO_Y + 1;

        // Mech汎用インベントリ
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(mechInventory, col + row * 9 + Pmvc01Entity.CONTAINER_GENERAL_ITEM_START_INDEX, offsetX + col * 18, offsetY + row * 18));
            }
        }

        offsetY = PLAYER_Y + 1;

        // プレイヤーインベントリ
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, offsetX + col * 18, offsetY + row * 18));
            }
        }
        for (int i = 0; i < 9; i++) {
            this.addSlot(new Slot(playerInventory, i, offsetX + i * 18, HOTBAR_Y + 1));
        }

        offsetX = CIRCUIT_X + 1;
        offsetY = CIRCUIT_Y + 1;

        for (int row = 0; row < 6; row++) {
            final CircuitPrefix pref = switch (row) {
                case 1 -> CircuitPrefix.OFFENCE;
                case 2 -> CircuitPrefix.DEFENCE;
                case 3 -> CircuitPrefix.MOBILITY;
                case 4 -> CircuitPrefix.ENERGY;
                case 5 -> CircuitPrefix.UTILITY;
                default -> CircuitPrefix.BALANCED;
            };

            for (int col = 0; col < 3; col++) {
                this.addSlot(
                        new MechCircuitSlot(
                                mechInventory,
                                col + row * 3 + Pmvc01Entity.CONTAINER_ADDITIONAL_CIRCUIT_START_INDEX,
                                offsetX + col * 18,
                                offsetY + row * CIRCUIT_ROW_HEIGHT,
                                mode,
                                false,
                                true,
                                col == 2,
                                pref,
                                item-> true
                        )
                );
            }
        }

        for (Slot slot : slots) {
            lastSlots.add(slot.getItem().copy());
        }

        this.mech = mech;
        if (mech != null) armWeaponRackEnabled.set(mech.hasArmWeaponRack() ? 1 : 0);
        this.accessor = consoleAccessor;
    }

    private void addEquipSlot(int index, Container mechInventory, Predicate<Item> pred, boolean modifiableOnViewMode, boolean single) {
        this.addSlot(new MechEquipSlot(mechInventory, index, equipSlotX(index), equipSlotY(index), pred, modifiableOnViewMode, single));
    }

    /** Whether the mech slot is one of the twelve part/weapon/extension slots. */
    public static boolean isPartsSlot(int slotNum) {
        return slotNum >= Pmvc01Entity.INV_PARTS_HEAD && slotNum <= Pmvc01Entity.INV_WEAPON_EXT2;
    }

    public static boolean isMagazineSlot(int slotNum) {
        return slotNum >= 12 && slotNum < 16;
    }

    /** Whether the slot has a whole row of the equip panel to itself (weapons) instead of half of one. */
    public static boolean isWeaponSlot(int slotNum) {
        return slotNum >= Pmvc01Entity.INV_WEAPON_RIGHT_HAND && slotNum <= Pmvc01Entity.INV_WEAPON_LEFT_SHOULDER;
    }

    public static int equipSlotX(int slotNum) {
        int x = EQUIP_X + 1;
        if (isMagazineSlot(slotNum)) {
            return x + 18;          // right next to the weapon it feeds
        }
        return isWeaponSlot(slotNum) ? x : x + (slotNum % 2) * EQUIP_COL_WIDTH;
    }

    public static int equipSlotY(int slotNum) {
        int y;
        if (slotNum < 6) {
            y = EQUIP_PARTS_Y + slotNum / 2 * EQUIP_ROW_HEIGHT;
        } else if (slotNum < 10) {
            y = EQUIP_WEAPONS_Y + (slotNum - 6) * EQUIP_ROW_HEIGHT;
        } else if (slotNum < 12) {
            y = EQUIP_WEAPONS_Y + 4 * EQUIP_ROW_HEIGHT;
        } else if (slotNum < 16) {
            y = EQUIP_WEAPONS_Y + (slotNum - 12) * EQUIP_ROW_HEIGHT;
        } else {
            y = EQUIP_SUPPLY_Y;
        }
        return y + 1;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);

        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;

        ItemStack stack = slot.getItem();
        result = stack.copy();

        // =========================
        // Mech → Player
        // =========================
        if (index >= MECH_START && index < MECH_END) {
            if (this.quickEquipSwap(slot, stack)) {
                return ItemStack.EMPTY;
            }
            if (!this.quickMoveCircuitToMatchingSlot(stack) && !this.quickEquip(stack) && !this.moveItemStackTo(stack, PLAYER_START, PLAYER_END, false)) {
                return ItemStack.EMPTY;
            }
        }

        // =========================
        // Player → Mech
        // =========================
        else if (index >= PLAYER_START && index < PLAYER_END) {
            if (this.quickEquipSwap(slot, stack)) {
                return ItemStack.EMPTY;
            }
            if (!this.quickMoveCircuitToMatchingSlot(stack) && !this.quickEquip(stack) && !this.moveItemStackTo(stack, MECH_START, MECH_END, false)) {
                return ItemStack.EMPTY;
            }
        }

        // パーツスロット
        else {
            // Equip and circuit slots: back to the player, or to the cargo when the player has no room.
            if (!this.moveItemStackTo(stack, PLAYER_START, PLAYER_END, false) && !this.moveItemStackTo(stack, MECH_START, MECH_END, false)) {
                return ItemStack.EMPTY;
            }
        }

        // =========================
        // 後処理
        // =========================
        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }

        return result;
    }

    /**
     * Shift-click from the cargo or the player inventory: a part goes to the first free equip slot that takes it, a
     * magazine to the magazine slot of a weapon that fires it, fuel and repair kits to their slot.
     */
    private boolean quickEquip(ItemStack stack) {
        if (stack.getItem() instanceof BasePartsItem.Magazine mag) {
            boolean moved = false;
            for (int weaponIdx = Pmvc01Entity.INV_WEAPON_RIGHT_HAND; weaponIdx <= Pmvc01Entity.INV_WEAPON_LEFT_SHOULDER && !stack.isEmpty(); weaponIdx++) {
                if (getSlot(weaponIdx).getItem().getItem() instanceof BasePartsItem.Weapon weapon && weapon.isMatchAmmo(mag)) {
                    int ammoIdx = getAmmoSlotIdx(weaponIdx);
                    moved |= this.moveItemStackTo(stack, ammoIdx, ammoIdx + 1, false);
                }
            }
            return moved;
        }

        if (stack.getItem() instanceof BasePartsItem.Fuel || stack.getItem() instanceof RepairKitItem) {
            return this.moveItemStackTo(stack, Pmvc01Entity.INV_FUEL, EQUIP_END, false);
        }

        for (int i = EQUIP_START; i <= Pmvc01Entity.INV_WEAPON_EXT2; i++) {
            Slot target = getSlot(i);
            if (!target.hasItem() && target.mayPlace(stack)) {
                target.setByPlayer(stack.split(1));
                target.setChanged();
                return true;
            }
        }

        return false;
    }

    /**
     * Shift-click on a frame part (head, body, arms, legs, generator, booster) while that slot is already taken:
     * the two trade places, so replacing a part is a single click.
     */
    private boolean quickEquipSwap(Slot source, ItemStack stack) {
        if (stack.getCount() != 1) {
            return false;
        }

        for (int i = Pmvc01Entity.INV_PARTS_HEAD; i <= Pmvc01Entity.INV_PARTS_BOOSTER; i++) {
            Slot target = getSlot(i);
            if (!target.mayPlace(stack)) {
                continue;
            }
            if (!target.hasItem()) {
                return false;
            }

            ItemStack equipped = target.getItem();
            target.setByPlayer(stack.copy());
            source.setByPlayer(equipped);
            target.setChanged();
            source.setChanged();
            return true;
        }

        return false;
    }

    private boolean quickMoveCircuitToMatchingSlot(ItemStack stack) {
        if (!(stack.getItem() instanceof CircuitItem)) {
            return false;
        }

        CircuitPrefix prefix =
                CircuitItemStackHelper.getPrefixOrDefault(stack);

        for (Slot slot : this.slots) {
            if (!(slot instanceof CircuitPrefixSlot circuitSlot)) {
                continue;
            }

            if (!circuitSlot.acceptsCircuitPrefix(prefix)) {
                continue;
            }

            if (slot.hasItem()) {
                continue;
            }

            if (!slot.mayPlace(stack)) {
                continue;
            }

            ItemStack moving =
                    stack.split(1);

            slot.set(moving);
            slot.setChanged();

            return true;
        }

        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        // no mech on the client
        return mech == null || !mech.isRemoved() && mech.distanceToSqr(player) < MAX_PLAYER_DISTANCE_SQR;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
    }

    public short getEntityId() {
        return entityId.getShort();
    }

    public void setEntityId(int id) {
        this.setData(0, (short) (id & 0xFFFF));
    }

    public short getTextureColor() {
        return textureColor.getShort();
    }

    public void setTextureColor(int id) {
        this.setData(1, id);
    }

    public short getMode() {
        return menuMode.getShort();
    }

    public void setMode(short id) {
        this.setData(2, id);
    }

    /** Server side: whether this menu was opened for the given mech. */
    public boolean isOpenedFor(Entity entity) {
        return mech != null && mech == entity;
    }

    /** Server side: somebody may have driven the mech away, or broken the workbench, while the menu was open. */
    private boolean isAtWorkbench() {
        return getMode() == MODE_ASSEMBLE && accessor != null && !accessor.isRemoved()
                && mech.distanceToSqr(Vec3.atCenterOf(accessor.getBlockPos())) < MAX_WORKBENCH_DISTANCE_SQR;
    }

    /** Server side. @return message for the player */
    public String startMechRepair() {
        if (!isAtWorkbench()) return "repair.unavailable";
        return mech.getMaintenance().startRepair() ? "repair" : "repair.full";
    }

    /**
     * Server side: in the workbench the supply robot restocks ammo and fuel for free; from the cockpit the mech can only
     * be restocked with what it or the pilot carries. @return message for the player
     */
    public String autoSupply() {
        if (getMode() != MODE_ASSEMBLE) {
            autoSupplyAll();
            return "autosupply";
        }
        if (!isAtWorkbench()) return "autosupply.unavailable";
        autoSupplySimpleItem(Pmvc01Entity.INV_REPAIR_KIT, stack -> stack.getItem() instanceof RepairKitItem);
        broadcastChanges();
        return mech.getMaintenance().startSupply() ? "autosupply.start" : "autosupply.full";
    }

    public static class ShortDataSlot extends DataSlot {
        private short value;

        @Override
        public int get() {
            return value & 0xFFFF; // int に拡張
        }

        @Override
        public void set(int value) {
            this.value = (short) value;
        }

        public short getShort() {
            return value;
        }

        public void setShort(short value) {
            this.value = value;
        }
    }

    public void setActivationForCircuitSlots(boolean flag) {
        for (int i = CIRCUIT_START; i < CIRCUIT_END; i++) {
            if (getSlot(i) instanceof MechPartsCustomSlot t) {
                t.setActive(flag);
            }
        }
    }

    private static class SimpleDataSlot extends DataSlot {
        private int val = 0;

        @Override
        public int get() {
            return val;
        }

        @Override
        public void set(int i) {
            this.val = i;
        }
    };

    private static boolean areExtensionUnitsCompatible(Item candidate, Item installed) {
        boolean candidateFlightFamily = candidate instanceof FlightUnitItem
                || candidate instanceof HoverUnitItem || candidate instanceof GliderUnitItem
                || candidate instanceof BuilderUnitItem;
        boolean installedFlightFamily = installed instanceof FlightUnitItem
                || installed instanceof HoverUnitItem || installed instanceof GliderUnitItem
                || installed instanceof BuilderUnitItem;
        return !candidateFlightFamily || !installedFlightFamily;
    }

    private static class MechCustomSlot extends Slot {
        protected final int mode;

        public MechCustomSlot(Container container, int index, int x, int y, int mode) {
            super(container, index, x, y);
            this.mode = mode;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            if (mode == 1) {
                return true;
            } else {
                return stack.getItem() instanceof BasePartsItem.Fuel || stack.getItem() instanceof BasePartsItem.Magazine;
            }
        }
    }

    public static class MechPartsCustomSlot extends MechCustomSlot {
        private final Predicate<Item> p;
        private final boolean isModifiableOnViewMode;
        private boolean isActive;

        public MechPartsCustomSlot(Container container, int index, int x, int y, int mode, boolean isModifiableOnViewMode, boolean isActive, Predicate<Item> p) {
            super(container, index, x, y, mode);
            this.p = p;
            this.isModifiableOnViewMode = isModifiableOnViewMode;
            this.isActive = isActive;
        }

        @Override
        public boolean isActive() {
            return isActive;
        }

        public void setActive(boolean flag) {
            this.isActive = flag;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            if (super.mayPlace(stack)) {
                var item = stack.getItem();
                return p.test(item);
            } else {
                return false;
            }
        }

        @Override
        public boolean mayPickup(Player player) {
            return isModifiableOnViewMode || mode == MODE_ASSEMBLE;
        }
    };


    public static class MechPartsCustomSlotSingle extends MechPartsCustomSlot {
        public MechPartsCustomSlotSingle(Container container, int index, int x, int y, int mode, boolean isModifiableOnViewMode, boolean isActive, Predicate<Item> p) {
            super(container, index, x, y, mode, isModifiableOnViewMode, isActive, p);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public int getMaxStackSize(ItemStack stack) {
            return 1;
        }
    };

    /**
     * A slot of the equip panel. It reads the menu mode from the synced data slot, so the client predicts clicks
     * the same way the server resolves them.
     */
    public class MechEquipSlot extends Slot {
        private final Predicate<Item> p;
        private final boolean modifiableOnViewMode;
        private final boolean single;

        public MechEquipSlot(Container container, int index, int x, int y, Predicate<Item> p, boolean modifiableOnViewMode, boolean single) {
            super(container, index, x, y);
            this.p = p;
            this.modifiableOnViewMode = modifiableOnViewMode;
            this.single = single;
        }

        /** False while the menu is opened from the cockpit and this slot can only be looked at. */
        public boolean isModifiable() {
            return modifiableOnViewMode || getMode() == MODE_ASSEMBLE;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return isModifiable() && p.test(stack.getItem());
        }

        @Override
        public boolean mayPickup(Player player) {
            return isModifiable();
        }

        @Override
        public int getMaxStackSize() {
            return single ? 1 : super.getMaxStackSize();
        }

        @Override
        public int getMaxStackSize(ItemStack stack) {
            return single ? 1 : super.getMaxStackSize(stack);
        }
    }

    public class MechCircuitSlot extends MechPartsCustomSlotSingle implements CircuitPrefixSlot {
        private final CircuitPrefix acceptedPrefix;
        private final boolean disablePlace;

        public MechCircuitSlot(
                Container container,
                int index,
                int x,
                int y,
                int mode,
                boolean isModifiableOnViewMode,
                boolean isActive,
                boolean disablePlace,
                CircuitPrefix acceptedPrefix,
                Predicate<Item> p) {
            super(container, index, x, y, mode, isModifiableOnViewMode, isActive, p);
            this.acceptedPrefix = acceptedPrefix;
            this.disablePlace = disablePlace;
        }

        @Override
        public CircuitPrefix acceptedPrefix() {
            return acceptedPrefix;
        }

        public boolean isDisablePlace() {
            return disablePlace;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            if (!super.mayPlace(stack) || this.isDisablePlace()) {
                return false;
            }

            if (!(stack.getItem() instanceof CircuitItem)) {
                return false;
            }

            CircuitPrefix stackPrefix =
                    CircuitItemStackHelper.getPrefixOrDefault(stack);

            return acceptedPrefix.id().equals(stackPrefix.id());
        }
    }

    public interface CircuitPrefixSlot {

        CircuitPrefix acceptedPrefix();

        default boolean acceptsCircuitPrefix(CircuitPrefix prefix) {
            return acceptedPrefix().id().equals(prefix.id());
        }
    }

    private Runnable inventoryChangedListener;

    public void setInventoryChangedListener(Runnable listener) {
        this.inventoryChangedListener = listener;
    }

    private NonNullList<ItemStack> lastSlots =
            NonNullList.create();

    @Override
    public void broadcastChanges() {
        if (mech != null) armWeaponRackEnabled.set(mech.hasArmWeaponRack() ? 1 : 0);
        super.broadcastChanges();

        boolean changed = false;

        for (int i = 0; i < slots.size(); i++) {

            ItemStack current = slots.get(i).getItem();
            ItemStack last = lastSlots.get(i);

            if (!ItemStack.matches(current, last)) {

                lastSlots.set(i, current.copy());

                changed = true;
            }
        }

        if (changed) {
            updateInventoryRevision();
        }

    }

    public static final int CMD_EQUIP = 1;
    public static final int CMD_UNEQUIP = 0;

    public void handlePartsChange(int command, int mechSlotIdx, int sourceSlotIdx) {
        if (command == CMD_EQUIP) {
            equipParts(mechSlotIdx, sourceSlotIdx);
        } else {
            unequipPart(mechSlotIdx);
        }
    }

    public boolean equipParts(int mechSlotIdx, int sourceSlotIdx) {
        if (sourceSlotIdx >= slots.size()) {
            return false;
        }

        if (!isVallidPartsIndex(mechSlotIdx)  || mechSlotIdx >= slots.size()) {
            return false;
        }

        Slot sourceSlot = getSlot(sourceSlotIdx);

        if (!sourceSlot.hasItem()) {
            return false;
        }

        ItemStack source = sourceSlot.getItem();

        // =====================================
        // Find mech slot
        // =====================================

        Slot mechInvSlot = getSlot(mechSlotIdx);
        ItemStack equipped = mechInvSlot.getItem();

        // Same rules as putting the item into the equip slot by hand (part type, extension pairing, view mode).
        if (!mechInvSlot.mayPlace(source)) {
            return false;
        }

        // =====================================
        // Swap
        // =====================================

        mechInvSlot.set(source.copy());
        sourceSlot.set(equipped);

        sourceSlot.setChanged();
        mechInvSlot.setChanged();

        broadcastChanges();

        return true;
    }

    public boolean unequipPart(
            int mechSlot
    ) {

        Slot slot = getSlot(mechSlot);

        if (!slot.hasItem()) {
            return false;
        }

        if (slot instanceof MechEquipSlot equipSlot && !equipSlot.isModifiable()) {
            return false;
        }

        ItemStack equipped =
                slot.getItem();

        boolean moved =
                moveItemStackTo(
                        equipped,
                        Pmvc01Entity.CONTAINER_GENERAL_ITEM_START_INDEX,
                        slots.size(),
                        false
                );

        if (!moved) {
            return false;
        }

        if (equipped.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        }

        slot.setChanged();

        broadcastChanges();

        return true;
    }

    private void autoSupplyAll() {
        // 武器4箇所
        autoSupplyWeaponAmmo(
                Pmvc01Entity.INV_WEAPON_RIGHT_HAND
        );

        autoSupplyWeaponAmmo(
                Pmvc01Entity.INV_WEAPON_LEFT_HAND
        );

        autoSupplyWeaponAmmo(
                Pmvc01Entity.INV_WEAPON_RIGHT_SHOULDER
        );

        autoSupplyWeaponAmmo(
                Pmvc01Entity.INV_WEAPON_LEFT_SHOULDER
        );

        // fuel

        autoSupplySimpleItem(
                Pmvc01Entity.INV_FUEL,
                stack -> stack.getItem() instanceof BasePartsItem.Fuel
        );

        broadcastChanges();
    }

    private void autoSupplyWeaponAmmo(
            int weaponSlotIndex
    ) {

        Slot weaponSlot = getSlot(weaponSlotIndex);

        if (!weaponSlot.hasItem()) {
            return;
        }

        ItemStack weaponStack = weaponSlot.getItem();

        if (!(weaponStack.getItem()
                instanceof BasePartsItem.Weapon weapon)) {
            return;
        }

        int ammoSlotIndex =
                getAmmoSlotIdx(weaponSlotIndex);

        fillTargetSlot(
                ammoSlotIndex,
                stack -> {
                    if (!(stack.getItem()
                            instanceof BasePartsItem.Magazine mag)) {
                        return false;
                    }

                    return weapon.isMatchAmmo(mag);
                }
        );
    }

    private void autoSupplySimpleItem(
            int targetSlot,
            Predicate<ItemStack> matcher
    ) {
        fillTargetSlot(
                targetSlot,
                matcher
        );
    }

    private void fillTargetSlot(
            int targetSlotIndex,
            Predicate<ItemStack> matcher
    ) {

        Slot targetSlot = getSlot(targetSlotIndex);

        ItemStack target =
                targetSlot.getItem();

        // =====================================
        // target validity
        // =====================================

        boolean targetInvalid =
                !target.isEmpty()
                        && !matcher.test(target);

        // =====================================
        // find first valid stack
        // =====================================

        int firstValidSlot = -1;

        int maxStack = 64;

        for (int i = 0; i < slots.size(); i++) {
            if (i < Pmvc01Entity.CONTAINER_GENERAL_ITEM_START_INDEX) {
                continue;
            }

            if (i == targetSlotIndex) {
                continue;
            }

            Slot slot = getSlot(i);

            if (!slot.hasItem()) {
                continue;
            }

            ItemStack stack = slot.getItem();

            if (!matcher.test(stack)) {
                continue;
            }

            firstValidSlot = i;

            maxStack = stack.getMaxStackSize();

            break;
        }

        // =====================================
        // invalid target handling
        // =====================================

        if (targetInvalid) {
            // 適合弾薬なし
            if (firstValidSlot < 0) {
                return;
            }

            Slot sourceSlot =
                    getSlot(firstValidSlot);

            ItemStack source =
                    sourceSlot.getItem();

            // swap
            sourceSlot.set(target);

            targetSlot.set(source);

            sourceSlot.setChanged();
            targetSlot.setChanged();

            target = source;
        }

        // =====================================
        // no valid source
        // =====================================

        if (firstValidSlot < 0 && target.isEmpty()) {
            return;
        }

        // =====================================
        // max stack
        // =====================================

        if (!target.isEmpty()) {
            maxStack = target.getMaxStackSize();
        }

        // =====================================
        // current
        // =====================================

        int currentCount =
                target.isEmpty()
                        ? 0
                        : target.getCount();

        int needed =
                maxStack - currentCount;

        if (needed <= 0) {
            return;
        }

        // =====================================
        // fill
        // =====================================

        for (int i = 0; i < slots.size(); i++) {

            if (i < Pmvc01Entity.CONTAINER_GENERAL_ITEM_START_INDEX) {
                continue;
            }

            if (i == targetSlotIndex) {
                continue;
            }

            Slot sourceSlot = getSlot(i);

            if (!sourceSlot.hasItem()) {
                continue;
            }

            ItemStack source =
                    sourceSlot.getItem();

            if (!matcher.test(source)) {
                continue;
            }

            // =================================
            // first insert
            // =================================

            if (target.isEmpty()) {

                int move =
                        Math.min(
                                needed,
                                source.getCount()
                        );

                ItemStack moved =
                        source.copy();

                moved.setCount(move);

                targetSlot.set(moved);

                source.shrink(move);

                target = moved;

                maxStack =
                        moved.getMaxStackSize();

                needed =
                        maxStack - target.getCount();

            } else {

                // 型違い禁止

                if (!ItemStack.isSameItemSameComponents(
                        target,
                        source
                )) {
                    continue;
                }

                int move =
                        Math.min(
                                needed,
                                source.getCount()
                        );

                target.grow(move);

                source.shrink(move);

                needed -= move;
            }

            // =================================
            // cleanup
            // =================================

            if (source.isEmpty()) {
                sourceSlot.set(ItemStack.EMPTY);
            }

            sourceSlot.setChanged();
            targetSlot.setChanged();

            if (needed <= 0) {
                break;
            }
        }
    }

    private void tryAutoLoadAmmo(int mechWeaponSlot) {
        Slot weaponSlot = getSlot(mechWeaponSlot);

        if (!weaponSlot.hasItem()) {
            return;
        } else if (!isVallidWeaponIndex(mechWeaponSlot)) {
            return;
        }

        ItemStack weaponStack = weaponSlot.getItem();

        if (!(weaponStack.getItem() instanceof BasePartsItem.Weapon weapon)) {
            return;
        }

        // =====================================
        // Find best ammo
        // =====================================

        int bestSlot = -1;
        int bestCount = -1;

        for (int i = 0; i < slots.size(); i++) {
            // Ammo slot 自身は除外
            if (i < Pmvc01Entity.CONTAINER_GENERAL_ITEM_START_INDEX ) {
                continue;
            }

            Slot slot = getSlot(i);

            if (!slot.hasItem()) {
                continue;
            }

            ItemStack stack = slot.getItem();
            if (!(stack.getItem() instanceof BasePartsItem.Magazine mag)) {
                continue;
            }

            if (!weapon.isMatchAmmo(mag)) {
                continue;
            }

            if (stack.getCount() > bestCount) {
                bestCount = stack.getCount();
                bestSlot = i;
            }
        }

        if (bestSlot < 0) {
            return;
        }

        // =====================================
        // Swap ammo
        // =====================================

        int ammoSlotIdx = getAmmoSlotIdx(mechWeaponSlot);

        Slot sourceAmmoSlot = getSlot(bestSlot);
        Slot mechAmmoSlot = getSlot(
                ammoSlotIdx
        );

        ItemStack sourceAmmo =
                sourceAmmoSlot.getItem();

        ItemStack equippedAmmo =
                mechAmmoSlot.getItem();

        mechAmmoSlot.set(sourceAmmo.copy());
        sourceAmmoSlot.set(equippedAmmo);

        sourceAmmoSlot.setChanged();
        mechAmmoSlot.setChanged();
    }

    private boolean isVallidPartsIndex(int index) {
        return index >= Pmvc01Entity.INV_PARTS_HEAD && index <= Pmvc01Entity.INV_WEAPON_EXT2;
    }

    private boolean isVallidWeaponIndex(int index) {
        return index >= Pmvc01Entity.INV_WEAPON_RIGHT_HAND && index <= Pmvc01Entity.INV_WEAPON_LEFT_SHOULDER;
    }

    private int getAmmoSlotIdx(int weaponInvIndex) {
        return weaponInvIndex + 6;
    }

    @Override
    public void slotsChanged(Container container) {
        super.slotsChanged(container);
        updateInventoryRevision();
    }

    private void updateInventoryRevision() {
        inventoryRevision.set(
                inventoryRevision.get() + 1
        );
    }

    public int getInventoryRevision() {
        return inventoryRevision.get();
    }

    public boolean isArmWeaponRackEnabled() {
        return armWeaponRackEnabled.get() != 0;
    }
}
