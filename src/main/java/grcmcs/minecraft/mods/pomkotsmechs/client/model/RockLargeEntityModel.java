package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.RockLargeEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.RockSmallEntity;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class RockLargeEntityModel extends GeoModel<RockLargeEntity> {
    @Override
    public Identifier getAnimationResource(RockLargeEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/rocklarge.animation.json");
    }

    @Override
    public Identifier getModelResource(RockLargeEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/rocklarge.geo.json");
    }

    @Override
    public Identifier getTextureResource(RockLargeEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/rock.png");
    }
}
