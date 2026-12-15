package grcmcs.minecraft.mods.pomkotsmechs.client.model.turret;

import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.turret.Pmt04Entity;
import net.minecraft.resources.Identifier;

public class Pmt04EntityModel extends GeoModel<Pmt04Entity> {
    @Override
    public Identifier getAnimationResource(Pmt04Entity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "pmt04");
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "pmt04");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/pms01.png");
    }
}
