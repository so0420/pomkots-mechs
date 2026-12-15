package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.BaseBossEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.Pmb08Entity;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class Pmb08EntityModel extends GeoModel<Pmb08Entity> {
    @Override
    public Identifier getAnimationResource(Pmb08Entity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/pmb08.animation.json");
    }

    @Override
    public Identifier getModelResource(Pmb08Entity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/pmb08.geo.json");
    }

    @Override
    public Identifier getTextureResource(Pmb08Entity animatable) {
        if (animatable.getAiMode() == BaseBossEntity.AI_MODE_INACTIVE) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/pmb01inactive.png");

        } else {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/pmb01.png");
        }
    }
}
