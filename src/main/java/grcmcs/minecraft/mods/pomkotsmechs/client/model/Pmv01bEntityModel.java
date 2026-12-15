package grcmcs.minecraft.mods.pomkotsmechs.client.model;


import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.Pmv01Entity;
import net.minecraft.resources.Identifier;
import com.geckolib.renderer.base.GeoRenderState;

public class Pmv01bEntityModel extends Pmv01EntityModel {
    @Override
    public Identifier getAnimationResource(Pmv01Entity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "pmv01b");
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "pmv01b");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/pmv01b.png");
    }
}