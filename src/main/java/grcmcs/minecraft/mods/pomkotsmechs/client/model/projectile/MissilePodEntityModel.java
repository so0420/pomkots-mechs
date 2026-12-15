package grcmcs.minecraft.mods.pomkotsmechs.client.model.projectile;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.custom.MissilePodEntity;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class MissilePodEntityModel extends GeoModel<MissilePodEntity> {
    @Override
    public Identifier getAnimationResource(MissilePodEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/projectile/missilepod.animation.json");
    }

    @Override
    public Identifier getModelResource(MissilePodEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/projectile/missilepod.geo.json");
    }

    @Override
    public Identifier getTextureResource(MissilePodEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/pmb02.png");
    }
}
