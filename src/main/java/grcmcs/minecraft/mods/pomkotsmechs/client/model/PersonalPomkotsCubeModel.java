package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.block.PersonalPomkotsCubeBlockEntity;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class PersonalPomkotsCubeModel extends GeoModel<PersonalPomkotsCubeBlockEntity> {
    @Override
    public Identifier getModelResource(PersonalPomkotsCubeBlockEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/pomkotscube.geo.json");
    }

    @Override
    public Identifier getTextureResource(PersonalPomkotsCubeBlockEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/block/personal_pomkots_cube.png");
    }

    @Override
    public Identifier getAnimationResource(PersonalPomkotsCubeBlockEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/pomkotscube.animation.json");
    }
}
