package grcmcs.minecraft.mods.pomkotsmechs.util;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * FIX(26.3): server-side record of players whose client camera was moved to another entity (cutscene / arena opening).
 * The camera is switched with a raw ClientboundSetCameraPacket, so ServerPlayer.getCamera() still returns the player.
 * 1.20.1 clients stopped feeding the walk input while the camera was detached; 26.3 clients keep sending the pressed keys,
 * so {@link PilotMoveInput} asks here instead.
 */
public final class DetachedCameraTracker {
    private static final Map<UUID, Entity> CAMERAS = new ConcurrentHashMap<>();

    private DetachedCameraTracker() {
    }

    public static void attach(ServerPlayer player, Entity camera) {
        CAMERAS.put(player.getUUID(), camera);
    }

    public static void restore(ServerPlayer player) {
        CAMERAS.remove(player.getUUID());
    }

    public static boolean isDetached(ServerPlayer player) {
        Entity camera = CAMERAS.get(player.getUUID());
        if (camera == null) return false;
        if (camera.isRemoved()) {
            CAMERAS.remove(player.getUUID(), camera);
            return false;
        }
        return true;
    }
}
