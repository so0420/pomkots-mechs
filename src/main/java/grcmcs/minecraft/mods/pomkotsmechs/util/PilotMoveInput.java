package grcmcs.minecraft.mods.pomkotsmechs.util;

import grcmcs.minecraft.mods.pomkotsmechs.client.input.LocalPilotMoveInput;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;

/**
 * FIX(26.3): strafe/forward move input of a mech pilot, with the 1.20.1 values of pilot.xxa / pilot.zza.
 * <p>
 * In 1.20.1 a riding LocalPlayer sent its xxa/zza every tick (ServerboundPlayerInputPacket) and
 * ServerPlayer.setPlayerInput copied them into the ServerPlayer, so server-side vehicle code could read pilot.xxa/zza.
 * 26.3 only stores the key states (ServerPlayer#getLastClientInput) and never writes ServerPlayer.xxa/zza, so they stay 0.
 * This rebuilds the 1.20.1 values: impulse +-1 per key pair (not normalized), times the sneak factor while crouching,
 * times the 0.98 decay LivingEntity.aiStep applied before the client sent them.
 * While the player's camera sits on a cutscene / arena camera the input is 0: the 1.20.1 client only fed its input into
 * xxa/zza while it was the camera entity (the old value then decayed by 0.98 per tick; this drops it at once).
 * NPC pilots (mobs) write xxa/zza themselves, so their fields are returned as-is.
 */
public final class PilotMoveInput {
    private static final float LEGACY_INPUT_DECAY = 0.98F;

    private PilotMoveInput() {
    }

    /** 1.20.1 pilot.xxa (left = +). */
    public static float strafe(LivingEntity pilot) {
        if (pilot instanceof ServerPlayer sp) {
            if (DetachedCameraTracker.isDetached(sp)) return 0.0F;
            Input in = sp.getLastClientInput();
            return legacyImpulse(in.left(), in.right(), sneakFactor(sp, in.shift()));
        }
        if (pilot.level().isClientSide() && pilot instanceof Player) {
            return LocalPilotMoveInput.strafe(pilot);
        }
        return pilot.xxa;
    }

    /** 1.20.1 pilot.zza (forward = +). */
    public static float forward(LivingEntity pilot) {
        if (pilot instanceof ServerPlayer sp) {
            if (DetachedCameraTracker.isDetached(sp)) return 0.0F;
            Input in = sp.getLastClientInput();
            return legacyImpulse(in.forward(), in.backward(), sneakFactor(sp, in.shift()));
        }
        if (pilot.level().isClientSide() && pilot instanceof Player) {
            return LocalPilotMoveInput.forward(pilot);
        }
        return pilot.zza;
    }

    /** 1.20.1 KeyboardInput.tick + LocalPlayer.aiStep: (pos == neg ? 0 : +-1) * (slow ? sneak factor : 1), then *0.98. */
    public static float legacyImpulse(boolean positive, boolean negative, float slowFactor) {
        float impulse = positive == negative ? 0.0F : (positive ? 1.0F : -1.0F);
        return impulse * slowFactor * LEGACY_INPUT_DECAY;
    }

    /** 1.20.1: crouching (shift held, not flying) scaled the impulse by clamp(0.3 + swift sneak bonus) = SNEAKING_SPEED. */
    private static float sneakFactor(ServerPlayer sp, boolean shift) {
        if (shift && !sp.getAbilities().flying) {
            return Mth.clamp((float) sp.getAttributeValue(Attributes.SNEAKING_SPEED), 0.0F, 1.0F);
        }
        return 1.0F;
    }
}
