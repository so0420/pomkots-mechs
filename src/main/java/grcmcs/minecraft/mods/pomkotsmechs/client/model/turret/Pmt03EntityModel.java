package grcmcs.minecraft.mods.pomkotsmechs.client.model.turret;

import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.turret.Pmt03Entity;
import net.minecraft.resources.Identifier;

public class Pmt03EntityModel extends GeoModel<Pmt03Entity> {
    @Override
    public Identifier getAnimationResource(Pmt03Entity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "pmt03");
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "pmt03");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/pms01.png");
    }

    // setCustomAnimations (head yaw/pitch on body/main) moved to Pmt03EntityRenderer.adjustModelBonesForRender (GeckoLib 5)
}
