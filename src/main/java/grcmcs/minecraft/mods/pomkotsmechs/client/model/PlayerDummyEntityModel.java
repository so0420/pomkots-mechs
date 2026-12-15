package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.PlayerDummyEntity;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class PlayerDummyEntityModel extends GeoModel<PlayerDummyEntity> {
    @Override
    public Identifier getAnimationResource(PlayerDummyEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/ossan.animation.json");
    }

    @Override
    public Identifier getModelResource(PlayerDummyEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/ossan.geo.json");
    }

    @Override
    public Identifier getTextureResource(PlayerDummyEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/ossan-genba.png");
    }
}
