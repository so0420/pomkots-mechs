package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.ExplosionEntity;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class ExplosionEntityModel extends GeoModel<ExplosionEntity> {
    @Override
    public Identifier getAnimationResource(ExplosionEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/explosion_low.animation.json");
    }

    @Override
    public Identifier getModelResource(ExplosionEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/explosion_low.geo.json");
    }

    @Override
    public Identifier getTextureResource(ExplosionEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/explosion.png");
    }
}
