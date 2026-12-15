package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.EarthraiseEntity;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class EarthraiseEntityModel extends GeoModel<EarthraiseEntity> {
    @Override
    public Identifier getAnimationResource(EarthraiseEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/earthraise.animation.json");
    }

    @Override
    public Identifier getModelResource(EarthraiseEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/earthraise.geo.json");
    }

    @Override
    public Identifier getTextureResource(EarthraiseEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/earthraise.png");
    }
}
