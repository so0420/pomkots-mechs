package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.event.DefenseShelterEntity;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class DefenseShelterEntityModel extends GeoModel<DefenseShelterEntity> {
    @Override
    public Identifier getModelResource(DefenseShelterEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/defense_shelter.geo.json");
    }

    @Override
    public Identifier getTextureResource(DefenseShelterEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/defense_shelter.png");
    }

    @Override
    public Identifier getAnimationResource(DefenseShelterEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/defense_shelter.animation.json");
    }
}
