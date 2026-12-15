package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.carrier.Pmc01Entity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.mob.Pms01Entity;
import net.minecraft.resources.Identifier;
import com.geckolib.model.GeoModel;
import net.minecraft.util.Mth;
import com.geckolib.renderer.base.GeoRenderState;

public class Pmc01EntityModel extends GeoModel<Pmc01Entity> {
    @Override
    public Identifier getAnimationResource(Pmc01Entity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "pmc01");
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "pmc01");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/pmc01.png");
    }
}
