package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.Pmv01Entity;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class Pmv01EntityModel extends GeoModel<Pmv01Entity> {

    @Override
    public Identifier getAnimationResource(Pmv01Entity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "pmv01");
    }

    @Override
    public Identifier getModelResource(Pmv01Entity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "pmv01");
    }

    @Override
    public Identifier getTextureResource(Pmv01Entity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/pmv01.png");
    }
}
