package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.MissileBaseEntity;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class MissileBaseEntityModel extends GeoModel<MissileBaseEntity> {
    @Override
    public Identifier getAnimationResource(MissileBaseEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/missile.animation.json");
    }

    @Override
    public Identifier getModelResource(MissileBaseEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/missile.geo.json");
    }

    @Override
    public Identifier getTextureResource(MissileBaseEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/missile.png");
    }
}
