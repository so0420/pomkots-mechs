package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.renderer.GeoItemRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.CartonItemModel;
import grcmcs.minecraft.mods.pomkotsmechs.items.CartonItem;

public class CartonItemRenderer extends GeoItemRenderer<CartonItem> {
    public CartonItemRenderer() {
        super(new CartonItemModel());
    }

    // PORT-NOTE(26.3): the 4.x renderByItem override only wrapped super in pushPose/popPose (no transform), so it is gone.
}
