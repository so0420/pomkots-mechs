package grcmcs.minecraft.mods.pomkotsmechs.client.model;


import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.Pmv01Entity;
import net.minecraft.resources.Identifier;

public class Pmv01bEntityModel extends Pmv01EntityModel {
    @Override
    public Identifier getAnimationResource(Pmv01Entity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/pmv01b.animation.json");
    }

    @Override
    public Identifier getModelResource(Pmv01Entity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/pmv01b.geo.json");
    }

    @Override
    public Identifier getTextureResource(Pmv01Entity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/pmv01b.png");
    }
}