package grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.BasePartsItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * The two jobs of the mech workbench that take a while: repairing the mech and restocking its ammo and fuel for free.
 * The server runs them; clients get the end time (and what is restocked) from the mech's entity data and play the
 * nano repair bots and the supply robot from it.
 */
public final class MechMaintenance {
    public static final int JOB_TICKS = 600;

    /** The supply robot needs this long to arrive, and again to leave. In between it loads {@link #LOADS} crates. */
    public static final int SUPPLY_TRAVEL_TICKS = 60;
    public static final int SUPPLY_LOAD_TICKS = 60;
    public static final int LOADS = (JOB_TICKS - 2 * SUPPLY_TRAVEL_TICKS) / SUPPLY_LOAD_TICKS;
    /** Tick of a load cycle on which the crate goes into the mech. */
    public static final int SUPPLY_INSERT_TICK = 42;

    private static final int HEAL_INTERVAL = 20;
    private static final double MAX_DISTANCE_SQR = 7.0D * 7.0D;

    private final Pmvc01Entity mech;
    private @Nullable Vec3 anchor;
    private int loadsDone;

    MechMaintenance(Pmvc01Entity mech) {
        this.mech = mech;
    }

    /** @return false when there is nothing to repair */
    public boolean startRepair() {
        if (mech.getRepairEndTime() != 0) return true;
        if (!mech.isAlive() || mech.getHealth() >= mech.getMaxHealth()) return false;
        anchor = mech.position();
        mech.setRepairEndTime(mech.level().getGameTime() + JOB_TICKS);
        return true;
    }

    /** @return false when everything is full already */
    public boolean startSupply() {
        if (mech.getSupplyEndTime() != 0) return true;
        int targets = 0;
        for (int slot = Pmvc01Entity.INV_WEAPON_RIGHT_HAND; slot <= Pmvc01Entity.INV_WEAPON_LEFT_SHOULDER; slot++) {
            if (needsAmmo(slot)) targets |= 1 << slot;
        }
        ItemStack fuel = mech.getItem(Pmvc01Entity.INV_FUEL);
        if (fuel.isEmpty() || fuel.getCount() < fuel.getMaxStackSize()) targets |= 1 << Pmvc01Entity.INV_FUEL;
        if (!mech.isAlive() || targets == 0) return false;

        anchor = mech.position();
        loadsDone = 0;
        mech.setSupplyTargets(targets);
        mech.setSupplyEndTime(mech.level().getGameTime() + JOB_TICKS);
        return true;
    }

    void tick(ServerLevel level) {
        long repairEnd = mech.getRepairEndTime();
        long supplyEnd = mech.getSupplyEndTime();
        if (repairEnd == 0 && supplyEnd == 0) return;

        if (anchor == null) anchor = mech.position();
        if (!mech.isAlive() || mech.position().distanceToSqr(anchor) > MAX_DISTANCE_SQR) {
            mech.setRepairEndTime(0);
            mech.setSupplyEndTime(0);
            return;
        }

        long now = level.getGameTime();
        if (repairEnd != 0) tickRepair((int) (repairEnd - now));
        if (supplyEnd != 0) tickSupply((int) (supplyEnd - now));
    }

    private void tickRepair(int remaining) {
        if (remaining <= 0) {
            mech.setHealth(mech.getMaxHealth());
            mech.setRepairEndTime(0);
        } else if (remaining % HEAL_INTERVAL == 0) {
            // spread over the rest of the job, so damage taken meanwhile is repaired as well
            mech.heal((mech.getMaxHealth() - mech.getHealth()) / (remaining / HEAL_INTERVAL + 1));
        }
    }

    private void tickSupply(int remaining) {
        int targets = mech.getSupplyTargets();
        int due = loadsDue(JOB_TICKS - remaining);
        while (loadsDone < due) {
            int slot = targetOfLoad(targets, loadsDone);
            int loadsLeft = 1;
            while (loadsDone + loadsLeft < LOADS && targetOfLoad(targets, loadsDone + loadsLeft) == slot) loadsLeft++;
            fill(slot, loadsLeft);
            loadsDone++;
        }
        if (remaining <= 0) mech.setSupplyEndTime(0);
    }

    /** Crates delivered this many ticks into a supply job. */
    static int loadsDue(int elapsed) {
        int loading = elapsed - SUPPLY_TRAVEL_TICKS - SUPPLY_INSERT_TICK;
        return loading < 0 ? 0 : Math.min(LOADS, loading / SUPPLY_LOAD_TICKS + 1);
    }

    /** Inventory slot the given crate is for: the targets share the crates evenly, one after the other. */
    public static int targetOfLoad(int targets, int load) {
        int nth = load * Integer.bitCount(targets) / LOADS;
        for (int slot = 0; slot < Integer.SIZE; slot++) {
            if ((targets & 1 << slot) != 0 && nth-- == 0) return slot;
        }
        return Pmvc01Entity.INV_FUEL;
    }

    private void fill(int slot, int loadsLeft) {
        if (slot == Pmvc01Entity.INV_FUEL) {
            addStock(slot, PomkotsMechs.PELLET.get(), loadsLeft);
            mech.onRestocked();
            return;
        }

        // the weapon may have been changed since the job was started
        if (!(mech.getItem(slot).getItem() instanceof BasePartsItem.Weapon weapon)) return;
        int ammoSlot = Pmvc01Entity.ammoSlotOf(slot);
        ItemStack loaded = mech.getItem(ammoSlot);
        Item magazine = loaded.getItem() instanceof BasePartsItem.Magazine mag && weapon.isMatchAmmo(mag) ? mag : findMagazine(weapon);
        if (magazine == null) return;
        if (!loaded.isEmpty() && loaded.getItem() != magazine) {
            mech.setItem(ammoSlot, ItemStack.EMPTY);
            stow(loaded);
        }
        addStock(ammoSlot, magazine, loadsLeft);
        mech.onRestocked();
        mech.getAmmoManager(slot).fillMagazine();
    }

    /** Brings the stack closer to full: completely with the last of the crates meant for it. */
    private void addStock(int slot, Item item, int loadsLeft) {
        ItemStack stack = mech.getItem(slot);
        if (stack.isEmpty()) {
            stack = new ItemStack(item);
            mech.setItem(slot, stack);
        }
        int missing = stack.getMaxStackSize() - stack.getCount();
        if (missing > 0) stack.grow((missing + loadsLeft - 1) / loadsLeft);
    }

    private void stow(ItemStack stack) {
        for (int i = Pmvc01Entity.CONTAINER_GENERAL_ITEM_START_INDEX; i < Pmvc01Entity.CONTAINER_ADDITIONAL_CIRCUIT_START_INDEX; i++) {
            if (mech.getItem(i).isEmpty()) {
                mech.setItem(i, stack);
                return;
            }
        }
        mech.spawnAtLocation((ServerLevel) mech.level(), stack);
    }

    private boolean needsAmmo(int weaponSlot) {
        if (!(mech.getItem(weaponSlot).getItem() instanceof BasePartsItem.Weapon weapon) || findMagazine(weapon) == null) return false;
        ItemStack loaded = mech.getItem(Pmvc01Entity.ammoSlotOf(weaponSlot));
        if (!(loaded.getItem() instanceof BasePartsItem.Magazine mag) || !weapon.isMatchAmmo(mag)) return true;
        Pmvc01Entity.AmmoManager ammo = mech.getAmmoManager(weaponSlot);
        return loaded.getCount() < loaded.getMaxStackSize() || ammo.getBulletNum() < ammo.getBulletNumPerMagazine();
    }

    private static @Nullable Item findMagazine(BasePartsItem.Weapon weapon) {
        for (Item item : List.of(PomkotsMechs.RIFLE_MAGAZINE.get(), PomkotsMechs.MACHINE_GUN_MAGAZINE.get(),
                PomkotsMechs.GATLING_MAGAZINE.get(), PomkotsMechs.SHOTGUN_MAGAZINE.get(), PomkotsMechs.GRENADE_MAGAZINE.get(),
                PomkotsMechs.MISSILE_MAGAZINE.get(), PomkotsMechs.MISSILE_LARGE_MAGAZINE.get())) {
            if (item instanceof BasePartsItem.Magazine magazine && weapon.isMatchAmmo(magazine)) return item;
        }
        return null;
    }

    int remainingTicks(long endTime) {
        return endTime == 0 ? 0 : (int) Math.max(1, endTime - mech.level().getGameTime());
    }

    /** Picks saved jobs up where they were; the game time went on while the mech was unloaded. */
    void resume(int repairTicks, int supplyTicks, int supplyTargets) {
        long now = mech.level().getGameTime();
        anchor = null;
        mech.setRepairEndTime(repairTicks > 0 ? now + repairTicks : 0);
        mech.setSupplyTargets(supplyTargets);
        mech.setSupplyEndTime(supplyTicks > 0 && supplyTargets != 0 ? now + supplyTicks : 0);
        loadsDone = loadsDue(JOB_TICKS - supplyTicks);
    }
}
