package grcmcs.minecraft.mods.pomkotsmechs.client.model.cockpit;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class CockpitHudModel extends GeoModel<CockpitHudAnimatable> {
    @Override
    public Identifier getAnimationResource(CockpitHudAnimatable animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/cockpit.animation.json");
    }

    @Override
    public Identifier getModelResource(CockpitHudAnimatable animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/cockpit.geo.json");
    }

    @Override
    public Identifier getTextureResource(CockpitHudAnimatable animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/cockpit/cockpit.png");
    }
}
