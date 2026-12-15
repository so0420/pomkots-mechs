package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.Pmv02Entity;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class Pmv02EntityModel extends GeoModel<Pmv02Entity> {

    @Override
    public Identifier getAnimationResource(Pmv02Entity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "pmv02");
    }

    @Override
    public Identifier getModelResource(Pmv02Entity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "pmv02");
    }

    @Override
    public Identifier getTextureResource(Pmv02Entity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/pmv02.png");
    }
}
