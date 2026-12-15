package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.KujiraEntity;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class KujiraEntityModel extends GeoModel<KujiraEntity> {
    @Override
    public Identifier getAnimationResource(KujiraEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/kujira.animation.json");
    }

    @Override
    public Identifier getModelResource(KujiraEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/kujira.geo.json");
    }

    @Override
    public Identifier getTextureResource(KujiraEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/kujira.png");
    }
}
