package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.GrenadeEntity;
import net.minecraft.resources.Identifier;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;

public class GrenadeEntityModel extends GeoModel<GrenadeEntity> {
    @Override
    public Identifier getAnimationResource(GrenadeEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "grenade");
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "grenade");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/grenade.png");
    }
}
