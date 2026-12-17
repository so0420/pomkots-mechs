package grcmcs.minecraft.mods.pomkotsmechs.mixin;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechsClient;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** FIX(26.3): draws the mod HUD where 1.20.1 ClientGuiEvent.RENDER_HUD ran. See PomkotsMechsClient.extractModHud. */
@Mixin(Hud.class)
public class HudModOverlayMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void pomkotsmechs$extractModHud(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        PomkotsMechsClient.extractModHud(graphics, deltaTracker);
    }
}
