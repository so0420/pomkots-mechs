package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.block.PomkotsCubeBlockEntity;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class PomkotsCubeModel extends GeoModel<PomkotsCubeBlockEntity> {
    @Override
    public Identifier getModelResource(PomkotsCubeBlockEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/pomkotscube.geo.json");
    }

    @Override
    public Identifier getTextureResource(PomkotsCubeBlockEntity animatable) {
        switch (animatable.getMode()) {
            case PomkotsCubeBlockEntity.MODE_BLUE:
                return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/block/pomkotscube.png");
            case PomkotsCubeBlockEntity.MODE_YELLOW:
                return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/block/pomkotscubeyellow.png");
            case PomkotsCubeBlockEntity.MODE_RED:
                return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/block/pomkotscubered.png");
            case PomkotsCubeBlockEntity.MODE_PURPLE:
                return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/block/pomkotscubepurple.png");
            default:
                return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/block/pomkotscube.png");
        }
    }

    @Override
    public Identifier getAnimationResource(PomkotsCubeBlockEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/pomkotscube.animation.json");
    }
}
