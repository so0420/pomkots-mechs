package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.block.PomkotsCubeBlockEntity;
import grcmcs.minecraft.mods.pomkotsmechs.block.PomkotsCubeBlockYellowEntity;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class PomkotsCubeYellowModel extends GeoModel<PomkotsCubeBlockYellowEntity>  {
    @Override
    public Identifier getModelResource(PomkotsCubeBlockYellowEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/pomkotscube_yellow.geo.json");
    }

    @Override
    public Identifier getTextureResource(PomkotsCubeBlockYellowEntity animatable) {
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
    public Identifier getAnimationResource(PomkotsCubeBlockYellowEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/pomkotscube.animation.json");
    }
}
