package grcmcs.minecraft.mods.pomkotsmechs.mixin.compat;

import grcmcs.minecraft.mods.pomkotsmechs.compat.LeawindCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Leawind's Third Person 3.x: keep the rider parallel with the camera while riding a Pomkots vehicle. See {@link LeawindCompat#mechRotationDecision()}. */
@Pseudo
@Mixin(targets = "io.github.leawind.thirdperson.internal.logic.scheduler.rotation.PlayerRotationStrategy", remap = false)
public abstract class LeawindPlayerRotationStrategyMixin {
    @Inject(method = "resolve", at = @At("HEAD"), cancellable = true, remap = false)
    private static void pomkotsmechs$parallelWithCameraInMech(CallbackInfoReturnable<Object> cir) {
        Object decision = LeawindCompat.mechRotationDecision();
        if (decision != null) {
            cir.setReturnValue(decision);
        }
    }
}
