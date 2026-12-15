package grcmcs.minecraft.mods.pomkotsmechs.client.model.cockpit;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;

public class CockpitHudAnimatable implements GeoAnimatable {

    protected final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<CockpitHudAnimatable>("attack", 2, event -> {
            return event.setAndContinue(RawAnimation.begin().thenPlayAndHold("animation.cockpit.idle"));
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    // PORT-NOTE(26.3): GeckoLib 5 has no getTick(Object); the frozen tick (0) is set by CockpitHudRenderer.addRenderData.
}
