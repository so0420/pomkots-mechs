package grcmcs.minecraft.mods.pomkotsmechs.entity.monster;

import com.geckolib.animation.RawAnimation;

/**
 * Looped animations that the monsters' controllers ask for every frame.
 * The then...() methods change a RawAnimation, so never chain on one of these.
 */
public final class MonsterAnimations {
    public static final RawAnimation PMB_FLY = loop("animation.pmb.fly");
    public static final RawAnimation PMB_IDLE = loop("animation.pmb.idle");
    public static final RawAnimation PMB_INACTIVE = loop("animation.pmb.inactive");
    public static final RawAnimation PMB_WALK = loop("animation.pmb.walk");
    public static final RawAnimation PMB_WALK_LEFT = loop("animation.pmb.walk_left");
    public static final RawAnimation PMB_WALK_RIGHT = loop("animation.pmb.walk_right");

    public static final RawAnimation PMB01_FLY = loop("animation.pmb01.fly");
    public static final RawAnimation PMB01_IDLE = loop("animation.pmb01.idle");
    public static final RawAnimation PMB01_INACTIVE = loop("animation.pmb01.inactive");
    public static final RawAnimation PMB01_WALK = loop("animation.pmb01.walk");
    public static final RawAnimation PMB01_WALK_LEFT = loop("animation.pmb01.walk_left");
    public static final RawAnimation PMB01_WALK_RIGHT = loop("animation.pmb01.walk_right");

    public static final RawAnimation PMB02_IDLE = loop("animation.pmb02.idle");
    public static final RawAnimation PMB02_INACTIVE = loop("animation.pmb02.inactive");

    public static final RawAnimation PMB03_FLY = loop("animation.pmb03.fly");
    public static final RawAnimation PMB03_IDLE = loop("animation.pmb03.idle");
    public static final RawAnimation PMB03_INACTIVE = loop("animation.pmb03.inactive");
    public static final RawAnimation PMB03_ROTOR = loop("animation.pmb03.rotor");
    public static final RawAnimation PMB03_WALK = loop("animation.pmb03.walk");
    public static final RawAnimation PMB03_WALK_LEFT = loop("animation.pmb03.walk_left");
    public static final RawAnimation PMB03_WALK_RIGHT = loop("animation.pmb03.walk_right");

    public static final RawAnimation PMC01_FLYING = loop("animation.pmc01.flying");
    public static final RawAnimation PMC01_IDLE = loop("animation.pmc01.idle");

    public static final RawAnimation PMS_DASH = loop("animation.pms.dash");
    public static final RawAnimation PMS_IDLE = loop("animation.pms.idle");
    public static final RawAnimation PMS_WALK = loop("animation.pms.walk");

    public static final RawAnimation PMT01_IDLE = loop("animation.pmt01.idle");

    public static final RawAnimation PMT02_IDLE = loop("animation.pmt02.idle");

    public static final RawAnimation PMT03_IDLE = loop("animation.pmt03.idle");

    public static final RawAnimation PMT04_IDLE = loop("animation.pmt04.idle");

    private MonsterAnimations() {
    }

    private static RawAnimation loop(String name) {
        return RawAnimation.begin().thenLoop(name);
    }
}
