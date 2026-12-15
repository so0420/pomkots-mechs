package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.block.PomkotsCubeBlockEntity;
import grcmcs.minecraft.mods.pomkotsmechs.block.PomkotsLeverBlockEntity;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class PomkotsLeverModel extends GeoModel<PomkotsLeverBlockEntity> {
    @Override
    public Identifier getModelResource(PomkotsLeverBlockEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/lever.geo.json");
    }

    @Override
    public Identifier getTextureResource(PomkotsLeverBlockEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/block/pomkotslever.png");
    }

    @Override
    public Identifier getAnimationResource(PomkotsLeverBlockEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/lever.animation.json");
    }
}
