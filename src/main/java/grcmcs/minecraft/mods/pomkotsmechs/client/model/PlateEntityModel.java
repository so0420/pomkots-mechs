package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.PlateEntity;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class PlateEntityModel extends GeoModel<PlateEntity> {
    @Override
    public Identifier getAnimationResource(PlateEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/plate.animation.json");
    }

    @Override
    public Identifier getModelResource(PlateEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/plate.geo.json");
    }

    @Override
    public Identifier getTextureResource(PlateEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/bossbox.png");
    }
}
