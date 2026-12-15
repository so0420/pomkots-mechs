package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.BulletEntity;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class BulletEntityModel extends GeoModel<BulletEntity> {
    @Override
    public Identifier getAnimationResource(BulletEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/bullet.animation.json");
    }

    @Override
    public Identifier getModelResource(BulletEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/bullet.geo.json");
    }

    @Override
    public Identifier getTextureResource(BulletEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/bullet.png");
    }
}
