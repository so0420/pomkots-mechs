package grcmcs.minecraft.mods.pomkotsmechs.items.parts.boosters;

import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.parts.boosters.BoosterItemRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.BasePartsItem;
import com.geckolib.animatable.manager.AnimatableManager;

public class KansaiItem extends BasePartsItem.Booster {

    public KansaiItem(Properties properties) {
        super(properties);
    }

    @Override
    public BoosterItemRenderer newRenderer() {
        return new BoosterItemRenderer();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {

    }

    @Override
    public String getPartsSeriesName() {
        return "kansai";
    }
}
