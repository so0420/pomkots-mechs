package grcmcs.minecraft.mods.pomkotsmechs.compat;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.platform.Platform;
import grcmcs.minecraft.mods.pomkotsmechs.util.Utils;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;
import org.jspecify.annotations.Nullable;

/**
 * Optional integration with Leawind's Third Person 3.x (26.3), done by reflection because the mod has no public API.
 * Only used when the mod is installed.
 */
public final class LeawindCompat {
    public static final String MOD_ID = "leawind_third_person";
    public static final boolean LOADED = Platform.isModLoaded(MOD_ID);

    private static final String PACKAGE = "io.github.leawind.thirdperson.internal.logic.";

    private static boolean decisionFailed = false;
    private static @Nullable Object parallelWithCameraDecision = null;

    private static boolean cameraFailed = false;
    private static @Nullable Method getInstance, isCameraControlEnabled, session, lookController, isInitialized, yawDegrees, pitchDegrees;

    private LeawindCompat() {}

    /**
     * Player rotation rule while riding a Pomkots vehicle. Leawind's default rule turns a passenger of a living vehicle
     * toward the movement direction and remaps WASD to camera space; Pomkots mechs follow the rider's yaw, so pressing
     * a side key turned the mech and made it walk backwards. "Parallel with Camera" keeps the vanilla third-person
     * behaviour (rider yaw = camera yaw). Returns null when the normal Leawind rule applies.
     */
    public static @Nullable Object mechRotationDecision() {
        if (decisionFailed || !Utils.isRidingPomkotsVehicle(Minecraft.getInstance().player)) {
            return null;
        }
        if (parallelWithCameraDecision == null) {
            try {
                Class<?> strategy = Class.forName(PACKAGE + "scheduler.rotation.PlayerRotationStrategy");
                Class<?> target = Class.forName(PACKAGE + "scheduler.rotation.PlayerRotationTarget");
                Object cameraRotation = null;
                for (Object constant : target.getEnumConstants()) {
                    if ("CAMERA_ROTATION".equals(((Enum<?>) constant).name())) {
                        cameraRotation = constant;
                    }
                }
                Method smooth = strategy.getDeclaredMethod("smooth", target, double.class);
                smooth.setAccessible(true);
                parallelWithCameraDecision = smooth.invoke(null, cameraRotation, 0.0);
            } catch (ReflectiveOperationException | RuntimeException e) {
                decisionFailed = true;
                PomkotsMechs.LOGGER.warn("Leawind's Third Person rotation integration is unavailable", e);
                return null;
            }
        }
        return parallelWithCameraDecision;
    }

    /**
     * Rotation of Leawind's camera ({yaw, pitch}) while Leawind controls it, else null. Leawind turns its camera instead
     * of the player when player.turn() is called, so code that turns the player by a delta has to measure that delta
     * from this rotation.
     */
    public static float @Nullable [] cameraRotation() {
        if (!LOADED || cameraFailed || !PerspectiveApiCompat.isLeawindCurrent()) {
            return null;
        }
        try {
            if (getInstance == null) {
                Class<?> runtime = Class.forName(PACKAGE + "base.BaseRuntime");
                Class<?> look = Class.forName(PACKAGE + "base.rotation.LookController");
                isCameraControlEnabled = runtime.getMethod("isCameraControlEnabled");
                session = runtime.getMethod("session");
                lookController = session.getReturnType().getMethod("lookController");
                isInitialized = look.getMethod("isInitialized");
                yawDegrees = look.getMethod("yawDegrees");
                pitchDegrees = look.getMethod("pitchDegrees");
                getInstance = runtime.getMethod("getInstance");
            }
            Object runtime = getInstance.invoke(null);
            if (!(Boolean) isCameraControlEnabled.invoke(runtime)) {
                return null;
            }
            Object look = lookController.invoke(session.invoke(runtime));
            if (!(Boolean) isInitialized.invoke(look)) {
                return null;
            }
            return new float[]{(Float) yawDegrees.invoke(look), (Float) pitchDegrees.invoke(look)};
        } catch (ReflectiveOperationException | RuntimeException e) {
            cameraFailed = true;
            PomkotsMechs.LOGGER.warn("Leawind's Third Person camera integration is unavailable", e);
            return null;
        }
    }
}
