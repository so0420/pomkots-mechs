package grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;

/**
 * Client side: when a part of a parked mech is replaced, the old part comes off and moves away before the new one moves
 * in and locks. Watches the synced parts, so it works for everybody who sees the mech, whatever changed the part.
 */
public final class MechPartsSwap {
    public static final int HEAD = 0;
    public static final int BODY = 1;
    public static final int ARMS = 2;
    public static final int LEGS = 3;
    public static final int RIGHT_ARM_WEAPON = 4;
    public static final int LEFT_ARM_WEAPON = 5;
    public static final int RIGHT_SHOULDER_WEAPON = 6;
    public static final int LEFT_SHOULDER_WEAPON = 7;
    public static final int EXTENSION_1 = 8;
    public static final int EXTENSION_2 = 9;
    private static final int SLOTS = 10;

    private static final int DETACH_TICKS = 16;
    private static final int ATTACH_TICKS = 20;

    /** What to draw for a slot: the part and how far it is from its place (0 attached, 1 gone). */
    public record View(ItemStack stack, float away) {}

    private final Pmvc01Entity mech;
    private final @Nullable ItemStack[] current = new ItemStack[SLOTS];
    private final ItemStack[] previous = new ItemStack[SLOTS];
    /** Ticks since the swap began, -1 while nothing moves. */
    private final int[] ticks = new int[SLOTS];

    MechPartsSwap(Pmvc01Entity mech) {
        this.mech = mech;
        // the mech can be drawn before its first tick
        Arrays.fill(ticks, -1);
    }

    private ItemStack live(int slot) {
        return switch (slot) {
            case HEAD -> mech.getHeadParts();
            case BODY -> mech.getBodyParts();
            case ARMS -> mech.getArmParts();
            case LEGS -> mech.getLegsParts();
            case RIGHT_ARM_WEAPON -> mech.getRightArmWeapon();
            case LEFT_ARM_WEAPON -> mech.getLeftArmWeapon();
            case RIGHT_SHOULDER_WEAPON -> mech.getRightShoulderWeapon();
            case LEFT_SHOULDER_WEAPON -> mech.getLeftShoulderWeapon();
            case EXTENSION_1 -> mech.getExtension1Weapon();
            default -> mech.getExtension2Weapon();
        };
    }

    void tick() {
        // parts only change in the workbench; a pilot moving a weapon to the shoulder rack has an animation already
        boolean animate = mech.getPassengers().isEmpty();
        boolean detached = false;
        boolean attached = false;

        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack now = live(slot);
            ItemStack before = current[slot];
            if (before == null || !animate) {
                ticks[slot] = -1;
            } else if (before.getItem() != now.getItem()) {
                // replaced again while the last one was still coming off: that one keeps going
                if (ticks[slot] < 0 || ticks[slot] >= DETACH_TICKS) {
                    previous[slot] = before;
                    ticks[slot] = before.isEmpty() ? DETACH_TICKS : 0;
                    detached |= !before.isEmpty();
                }
            } else if (ticks[slot] >= 0) {
                ticks[slot]++;
                boolean nothingToAttach = now.isEmpty() && ticks[slot] >= DETACH_TICKS;
                if (nothingToAttach || ticks[slot] >= DETACH_TICKS + ATTACH_TICKS) {
                    ticks[slot] = -1;
                    attached |= !nothingToAttach;
                }
            }
            current[slot] = now;
        }

        if (detached) mech.playSoundPublic(PomkotsMechs.SE_PART_DETACH.get());
        if (attached) mech.playSoundPublic(PomkotsMechs.SE_PART_ATTACH.get());
    }

    public View view(int slot, float partialTick) {
        if (ticks[slot] < 0) return new View(live(slot), 0);

        float time = ticks[slot] + partialTick;
        if (ticks[slot] < DETACH_TICKS) {
            float x = Math.min(1, time / DETACH_TICKS);
            return new View(previous[slot], x * x);
        }
        // glides in, waits a hair away from the joint and snaps into place
        float x = Math.min(1, (time - DETACH_TICKS) / ATTACH_TICKS);
        float away = x < 0.8F ? 0.1F + 0.9F * (1 - x / 0.8F) * (1 - x / 0.8F) : 0.1F * (1 - (x - 0.8F) / 0.2F);
        return new View(live(slot), away);
    }
}
