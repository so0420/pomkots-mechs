package grcmcs.minecraft.mods.pomkotsmechs.client.input;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.compat.PerspectiveApiCompat;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.Pmvc01Entity;
import grcmcs.minecraft.mods.pomkotsmechs.platform.Platform;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;

public class MechCameraHandler {
    /** Leawind's Third Person 3.x switches perspectives through Perspective API; the vanilla camera type is only its mirror. */
    private static final boolean PERSPECTIVE_API = Platform.isModLoaded(PerspectiveApiCompat.MOD_ID);

    private static CameraType prevCamera = null;
    private static boolean wasRiding = false;

    public static void init() {
        if (PERSPECTIVE_API) PerspectiveApiCompat.init();
    }

    public static void tick(Minecraft mc) {
        if (mc.player == null || !PomkotsMechs.CONFIG.forceThirdPersonViewWhenRidingMech) {
            if (PERSPECTIVE_API && wasRiding) PerspectiveApiCompat.onDismount();
            wasRiding = false;
            return;
        }

        boolean riding = mc.player.getVehicle() instanceof Pmvc01Entity;

        // 乗った瞬間
        if (riding && !wasRiding) {
            if (PERSPECTIVE_API) {
                PerspectiveApiCompat.onMount();
            } else {
                prevCamera = mc.options.getCameraType();
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
        }

        // 降りた瞬間
        if (!riding && wasRiding) {
            if (PERSPECTIVE_API) {
                PerspectiveApiCompat.onDismount();
            } else if (prevCamera != null) {
                mc.options.setCameraType(prevCamera);
                prevCamera = null;
            } else {
                mc.options.setCameraType(CameraType.FIRST_PERSON);
            }
        }

        wasRiding = riding;
    }
}