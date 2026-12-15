package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.Pmv02Entity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.Pmv03pEntity;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class Pmv03pEntityModel extends GeoModel<Pmv03pEntity> {

    @Override
    public Identifier getAnimationResource(Pmv03pEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "pmv03p");
    }

    @Override
    public Identifier getModelResource(Pmv03pEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "pmv03p");
    }

    @Override
    public Identifier getTextureResource(Pmv03pEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/pmv03p.png");
    }
}
