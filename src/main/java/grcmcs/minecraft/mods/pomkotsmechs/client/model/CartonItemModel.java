package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.items.CartonItem;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class CartonItemModel extends GeoModel<CartonItem> {
    @Override
    public Identifier getAnimationResource(CartonItem animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/carton.animation.json");
    }

    @Override
    public Identifier getTextureResource(CartonItem animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/item/carton.png");

    }

    @Override
    public Identifier getModelResource(CartonItem animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/carton.geo.json");
    }
}
