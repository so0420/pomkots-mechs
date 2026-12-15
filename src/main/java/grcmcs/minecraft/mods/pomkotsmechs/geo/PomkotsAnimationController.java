package grcmcs.minecraft.mods.pomkotsmechs.geo;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animation.AnimationController;

/** 26.3 port (GeckoLib 5): keeps the 4.4.9 controller name and forceAnimationReset() semantics. */
public class PomkotsAnimationController<T extends GeoAnimatable> extends AnimationController<T> {
    public PomkotsAnimationController(AnimationStateHandler<T> h) { super("base_controller", 0, h); }

    public PomkotsAnimationController(int ticks, AnimationStateHandler<T> h) { super("base_controller", ticks, h); }

    public PomkotsAnimationController(String name, int ticks, AnimationStateHandler<T> h) { super(name, ticks, h); }

    /** 4.4.9 semantics: the next setAnimation() restarts even if it is the same RawAnimation. */
    public void forceAnimationReset() { this.currentRawAnimation = null; }

    public static void forceAnimationReset(AnimationController<?> c) {
        if (c instanceof PomkotsAnimationController<?> p) p.forceAnimationReset();
        else c.reset();
    }
}
