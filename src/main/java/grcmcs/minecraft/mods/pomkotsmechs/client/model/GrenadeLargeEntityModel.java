package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.GrenadeLargeEntity;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class GrenadeLargeEntityModel extends GeoModel<GrenadeLargeEntity> {
    @Override
    public Identifier getAnimationResource(GrenadeLargeEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/grenade.animation.json");
    }

    @Override
    public Identifier getModelResource(GrenadeLargeEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/grenade.geo.json");
    }

    @Override
    public Identifier getTextureResource(GrenadeLargeEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/grenade.png");
    }
}
