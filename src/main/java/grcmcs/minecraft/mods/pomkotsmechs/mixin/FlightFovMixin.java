package grcmcs.minecraft.mods.pomkotsmechs.mixin;

import grcmcs.minecraft.mods.pomkotsmechs.client.misc.FlightSpeedEffects;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// PORT-NOTE(26.3): GameRenderer.getFov(Camera, float, boolean) is gone; the world FOV (the old useFovSetting=true path) is
// Camera.calculateFov(float). The hand/HUD FOV (calculateHudFov) was not boosted before either.
@Mixin(Camera.class)
public abstract class FlightFovMixin {
    @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
    private void pomkotsmechs$flightBoostFov(float partialTick, CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue((float) (cir.getReturnValue() + FlightSpeedEffects.boostBlend() * 11.0D));
    }
}
