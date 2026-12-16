package grcmcs.minecraft.mods.pomkotsmechs.client.input;

import grcmcs.minecraft.mods.pomkotsmechs.util.PilotMoveInput;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Input;

/**
 * FIX(26.3): client half of {@link PilotMoveInput} (only called on the client).
 * 26.3 LocalPlayer.xxa/zza are normalized/square-mapped (diagonals ~0.71 instead of 0.98), so rebuild the 1.20.1 values
 * from the pressed keys of the local player. Other players keep their own xxa/zza, like in 1.20.1.
 */
public final class LocalPilotMoveInput {
    private LocalPilotMoveInput() {
    }

    public static float strafe(LivingEntity pilot) {
        if (pilot instanceof LocalPlayer lp && isControlledCamera(lp)) {
            Input in = lp.input.keyPresses;
            return PilotMoveInput.legacyImpulse(in.left(), in.right(), sneakFactor(lp));
        }
        return pilot.xxa;
    }

    public static float forward(LivingEntity pilot) {
        if (pilot instanceof LocalPlayer lp && isControlledCamera(lp)) {
            Input in = lp.input.keyPresses;
            return PilotMoveInput.legacyImpulse(in.forward(), in.backward(), sneakFactor(lp));
        }
        return pilot.zza;
    }

    // 1.20.1 LocalPlayer.serverAiStep only copied the input into xxa/zza while it was the camera entity.
    private static boolean isControlledCamera(LocalPlayer lp) {
        return Minecraft.getInstance().getCameraEntity() == lp;
    }

    private static float sneakFactor(LocalPlayer lp) {
        return lp.isMovingSlowly()
                ? Mth.clamp((float) lp.getAttributeValue(Attributes.SNEAKING_SPEED), 0.0F, 1.0F)
                : 1.0F;
    }
}
