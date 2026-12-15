package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.EarthbreakEntity;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class EarthbreakEntityModel extends GeoModel<EarthbreakEntity> {
    @Override
    public Identifier getAnimationResource(EarthbreakEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/earthbreak.animation.json");
    }

    @Override
    public Identifier getModelResource(EarthbreakEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/earthbreak.geo.json");
    }

    @Override
    public Identifier getTextureResource(EarthbreakEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/earthbreak.png");
    }
}
