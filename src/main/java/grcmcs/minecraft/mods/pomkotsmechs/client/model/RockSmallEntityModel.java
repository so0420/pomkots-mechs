package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.ExplosionEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.RockSmallEntity;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class RockSmallEntityModel extends GeoModel<RockSmallEntity> {
    @Override
    public Identifier getAnimationResource(RockSmallEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "rocksmall");
    }

    @Override
    public Identifier getModelResource(RockSmallEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "rocksmall");
    }

    @Override
    public Identifier getTextureResource(RockSmallEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/rock.png");
    }
}
