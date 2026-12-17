package grcmcs.minecraft.mods.pomkotsmechs.client.input;

import com.mojang.blaze3d.platform.InputConstants;
import grcmcs.minecraft.mods.pomkotsmechs.util.Utils;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * FIX(26.3): in 1.20.1 KeyMapping.MAP held one mapping per key (the last registered won), so the mech keys took L
 * (evasion) from key.advancements. 26.3 fires every mapping bound to a key, and the new global key.friends (O) consumes
 * the press before any mapping sees it (left shoulder weapon). While piloting, mech keys win again; on foot the vanilla
 * bindings behave normally.
 */
public final class MechKeyPriority {
    private static final List<KeyMapping> MECH_KEYS = new ArrayList<>();

    private MechKeyPriority() {
    }

    static void register(KeyMapping mapping) {
        MECH_KEYS.add(mapping);
    }

    public static List<KeyMapping> mechKeys() {
        return Collections.unmodifiableList(MECH_KEYS);
    }

    public static boolean isMechKey(KeyMapping mapping) {
        return MECH_KEYS.contains(mapping);
    }

    public static boolean isBoundToMechKey(InputConstants.Key key) {
        for (KeyMapping mapping : MECH_KEYS) {
            if (mapping.matches(key)) {
                return true;
            }
        }
        return false;
    }

    public static boolean active() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && Utils.isRidingPomkotsControllable(mc.player);
    }
}
