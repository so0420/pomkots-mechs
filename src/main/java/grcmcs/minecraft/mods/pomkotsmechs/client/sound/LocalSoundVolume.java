package grcmcs.minecraft.mods.pomkotsmechs.client.sound;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/**
 * Distance falloff of an entity sound for the local player. Client only: callers must check level().isClientSide()
 * first, so a dedicated server never loads this class (it references net.minecraft.client.Minecraft).
 */
public final class LocalSoundVolume {
    private LocalSoundVolume() {
    }

    public static float compute(Entity source, double maxDistance) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return 0f;

        double distance = player.distanceTo(source);
        if (distance > maxDistance) return 0f;

        float volume = 1.0f - (float)(distance / maxDistance);

        return Mth.clamp(volume, 0f, 1f);
    }
}
