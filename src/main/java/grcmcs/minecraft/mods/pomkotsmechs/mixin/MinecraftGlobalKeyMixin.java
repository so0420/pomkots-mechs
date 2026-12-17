package grcmcs.minecraft.mods.pomkotsmechs.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import grcmcs.minecraft.mods.pomkotsmechs.client.input.MechKeyPriority;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * FIX(26.3): the new key.friends (default O) is a global key handled before the key mappings, so it swallowed the
 * default left shoulder weapon key. While piloting, a key bound to a mech key is not treated as the friends key.
 * Fullscreen and screenshot keys are untouched.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftGlobalKeyMixin {
    @Inject(method = "handleGlobalKeyPress", at = @At("HEAD"), cancellable = true)
    private void pomkotsmechs$mechKeysBeforeFriends(InputConstants.Key key, boolean controlDown, CallbackInfoReturnable<Boolean> cir) {
        Minecraft self = (Minecraft) (Object) this;
        if (self.gui.screen() == null
                && self.options.keyFriends.matches(key)
                && !self.options.keyFullscreen.matches(key)
                && !self.options.keyScreenshot.matches(key)
                && MechKeyPriority.active()
                && MechKeyPriority.isBoundToMechKey(key)) {
            cir.setReturnValue(false);
        }
    }
}
