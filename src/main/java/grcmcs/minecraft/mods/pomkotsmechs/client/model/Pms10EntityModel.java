package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.mob.Pms10Entity;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class Pms10EntityModel extends GeoModel<Pms10Entity> {
    @Override
    public Identifier getAnimationResource(Pms10Entity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/pms10.animation.json");
    }

    @Override
    public Identifier getModelResource(Pms10Entity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/pms10.geo.json");
    }

    @Override
    public Identifier getTextureResource(Pms10Entity animatable) {
        if (animatable.getMode() == Pms10Entity.MODE_BLUE) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/pms01blue.png");
        } else if (animatable.getMode() == Pms10Entity.MODE_RED) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/pms01.png");
        } else {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/pms01yellow.png");
        }
    }
}
