package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.GrenadeEntity;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class GrenadeEntityModel extends GeoModel<GrenadeEntity> {
    @Override
    public Identifier getAnimationResource(GrenadeEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/grenade.animation.json");
    }

    @Override
    public Identifier getModelResource(GrenadeEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/grenade.geo.json");
    }

    @Override
    public Identifier getTextureResource(GrenadeEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/grenade.png");
    }
}
