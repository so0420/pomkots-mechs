package grcmcs.minecraft.mods.pomkotsmechs.client.model.cockpit;

import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import net.minecraft.resources.Identifier;

public class CockpitHudModel extends GeoModel<CockpitHudAnimatable> {
    @Override
    public Identifier getAnimationResource(CockpitHudAnimatable animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "cockpit");
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "cockpit");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/cockpit/cockpit.png");
    }
}
