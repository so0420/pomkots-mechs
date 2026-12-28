package grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.parts.BossPartsItemRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.BossPartsItem;

/** Tentacle of PMB12MK2: curls up at rest and stretches out to fire the charge laser of Kutara. */
public class Pmb12mk2TentacleItem extends KutaraItem {
    public Pmb12mk2TentacleItem(Properties properties) {
        super(properties);
    }

    @Override
    public Object newRenderer() {
        return new BossPartsItemRenderer.Weapon<Pmb12mk2TentacleItem>(BossPartsItem.Series.PMB12MK2, "pmb12mk2tentacle", true, "pmb12mk2tentacle");
    }

    @Override
    public String getPartsSeriesName() {
        return "pmb12mk2tentacle";
    }

    @Override
    public String getDefaultColor() {
        return BossPartsItem.Series.PMB12MK2.color;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("Activation", 5,
                state -> state.setAndContinue(RawAnimation.begin().thenLoop("animation.kutara.idle")))
                .triggerableAnim("idle", RawAnimation.begin().thenLoop("animation.kutara.idle"))
                .triggerableAnim("charge1", RawAnimation.begin().thenLoop("animation.kutara.charge1"))
                .triggerableAnim("charge2", RawAnimation.begin().thenLoop("animation.kutara.charge2"))
                .triggerableAnim("charge3", RawAnimation.begin().thenLoop("animation.kutara.charge3"))
                .triggerableAnim("fire", RawAnimation.begin()
                        .thenPlay("animation.kutara.fire")
                        .thenLoop("animation.kutara.idle"))
                .triggerableAnim("fire_sustain", RawAnimation.begin()
                        .thenPlay("animation.kutara.fire")
                        .thenLoop("animation.kutara.fire_sustain")));
    }
}
