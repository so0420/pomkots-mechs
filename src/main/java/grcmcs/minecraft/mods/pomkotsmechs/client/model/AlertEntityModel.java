package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.custom.AlertEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.custom.AlertRedEntity;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class AlertEntityModel extends GeoModel<AlertEntity> {
    @Override
    public Identifier getAnimationResource(AlertEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/alert.animation.json");
    }

    @Override
    public Identifier getModelResource(AlertEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/alert.geo.json");
    }

    @Override
    public Identifier getTextureResource(AlertEntity animatable) {
        if (animatable instanceof AlertRedEntity) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/alertred.png");
        } else {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/alert.png");
        }
    }
}
