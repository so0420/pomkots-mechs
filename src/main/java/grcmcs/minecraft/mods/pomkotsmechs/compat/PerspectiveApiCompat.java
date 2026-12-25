package grcmcs.minecraft.mods.pomkotsmechs.compat;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import io.github.leawind.perspectiveapi.api.Perspective;
import io.github.leawind.perspectiveapi.api.PerspectiveAPI;
import io.github.leawind.perspectiveapi.api.PerspectiveBehavior;
import io.github.leawind.perspectiveapi.api.PerspectiveSwitcher;
import io.github.leawind.perspectiveapi.api.PerspectiveSwitcherBehavior;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

/**
 * Client only. Call only when the {@code perspective_api} mod is loaded (Leawind's Third Person 3.x depends on it).
 * <p>
 * With Perspective API the vanilla camera type is only a mirror of the current perspective, so setting
 * {@code options.setCameraType(THIRD_PERSON_BACK)} on mount (MechCameraHandler) leaves Perspective API on first person and
 * Leawind's camera never activates. Instead an override asks for Leawind's third person (or Perspective API's own third
 * person back) while the mech is ridden, until the player picks another perspective with the perspective switcher (F5).
 */
public final class PerspectiveApiCompat {
    public static final String MOD_ID = "perspective_api";

    private static final String LEAWIND_THIRD_PERSON = "leawind_third_person.third_person";
    private static final String THIRD_PERSON_BACK = "perspective_api.third_person_back";
    private static final int OVERRIDE_PRIORITY = 1000;

    private static boolean forcing = false;
    private static boolean captureSelection = false;
    private static @Nullable String selectionAtMount = null;

    private PerspectiveApiCompat() {}

    public static void init() {
        try {
            PerspectiveAPI.runWhenReady("pomkotsmechs.mech_third_person",
                    () -> PerspectiveAPI.getOverrideChain().register(OVERRIDE_PRIORITY, PerspectiveApiCompat::resolve));
        } catch (Throwable t) {
            // An incompatible Perspective API version must not stop the game; mounting then keeps Perspective API's perspective.
            PomkotsMechs.LOGGER.warn("Perspective API compat disabled", t);
        }
    }

    /** Mount: switch to third person unless the player already uses a third person perspective. */
    public static void onMount() {
        forcing = true;
        captureSelection = true;
    }

    /** Dismount: drop the override; Perspective API goes back to the perspective selected in its switcher. */
    public static void onDismount() {
        forcing = false;
        captureSelection = false;
        selectionAtMount = null;
    }

    private static @Nullable String resolve() {
        if (!forcing) return null;

        String selected = selectedPerspectiveId();
        if (captureSelection) {
            captureSelection = false;
            selectionAtMount = selected;
            if (!isFirstPerson(selected)) {
                // Already in a third person perspective (Leawind's or another): keep the player's choice.
                forcing = false;
                return null;
            }
        } else if (!Objects.equals(selected, selectionAtMount)) {
            // The player switched perspective (F5) while riding: follow the switcher from now on.
            forcing = false;
            return null;
        }

        return PerspectiveAPI.getRegistry().contains(LEAWIND_THIRD_PERSON) ? LEAWIND_THIRD_PERSON : THIRD_PERSON_BACK;
    }

    private static boolean isFirstPerson(@Nullable String id) {
        if (id == null) return true;
        Perspective perspective = PerspectiveAPI.getRegistry().get(id);
        return perspective == null || perspective.info().baseType() == PerspectiveBehavior.BaseType.FIRST_PERSON;
    }

    private static @Nullable String selectedPerspectiveId() {
        try {
            PerspectiveSwitcher switcher = PerspectiveAPI.getSwitcherManager().getSelectedSwitcher();
            return switcher instanceof PerspectiveSwitcherBehavior behavior ? behavior.getSelectedPerspectiveId() : null;
        } catch (IllegalStateException e) {
            return null;
        }
    }

    /** True while Leawind's Third Person is the current perspective. Only call when Perspective API is loaded. */
    public static boolean isLeawindCurrent() {
        Perspective current = PerspectiveAPI.getCurrent();
        return current != null && LEAWIND_THIRD_PERSON.equals(current.info().id());
    }
}
