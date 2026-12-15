package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.BulletMiddleEntity;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class BulletMiddleEntityModel extends GeoModel<BulletMiddleEntity> {
    @Override
    public Identifier getAnimationResource(BulletMiddleEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/bulletmiddle.animation.json");
    }

    @Override
    public Identifier getModelResource(BulletMiddleEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/bulletmiddle.geo.json");
    }

    @Override
    public Identifier getTextureResource(BulletMiddleEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/bulletmiddle.png");
    }
}
