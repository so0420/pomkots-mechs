package grcmcs.minecraft.mods.pomkotsmechs.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import grcmcs.minecraft.mods.pomkotsmechs.client.input.MechKeyPriority;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Map;

/**
 * FIX(26.3): KeyMapping.MAP is Map<Key, List<KeyMapping>> now, so a key shared by a mech key and a vanilla key
 * (default L = evasion + advancements) fires both. 1.20.1 kept only the last registered mapping (the mech key).
 * While piloting, presses and clicks go to the mech mappings only; releases still reach every mapping.
 */
@Mixin(KeyMapping.class)
public abstract class KeyMappingPriorityMixin {
    @Shadow
    @Final
    private static Map<InputConstants.Key, List<KeyMapping>> MAP;

    @Inject(method = "click", at = @At("HEAD"), cancellable = true)
    private static void pomkotsmechs$clickMechKeysOnly(InputConstants.Key key, CallbackInfo ci) {
        if (pomkotsmechs$shouldPreferMechKeys(key)) {
            for (KeyMapping mapping : MAP.get(key)) {
                if (MechKeyPriority.isMechKey(mapping)) {
                    ((KeyMappingAccessor) mapping).pomkotsmechs$setClickCount(((KeyMappingAccessor) mapping).pomkotsmechs$getClickCount() + 1);
                }
            }
            ci.cancel();
        }
    }

    @Inject(method = "set", at = @At("HEAD"), cancellable = true)
    private static void pomkotsmechs$pressMechKeysOnly(InputConstants.Key key, boolean state, CallbackInfo ci) {
        if (state && pomkotsmechs$shouldPreferMechKeys(key)) {
            for (KeyMapping mapping : MAP.get(key)) {
                if (MechKeyPriority.isMechKey(mapping)) {
                    mapping.setDown(true);
                }
            }
            ci.cancel();
        }
    }

    private static boolean pomkotsmechs$shouldPreferMechKeys(InputConstants.Key key) {
        List<KeyMapping> mappings = MAP.get(key);
        if (mappings == null || mappings.size() < 2 || !MechKeyPriority.active()) {
            return false;
        }
        boolean hasMech = false;
        boolean hasOther = false;
        for (KeyMapping mapping : mappings) {
            if (MechKeyPriority.isMechKey(mapping)) {
                hasMech = true;
            } else {
                hasOther = true;
            }
        }
        return hasMech && hasOther;
    }
}
