package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.ExplosionEntity;
import net.minecraft.resources.Identifier;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;

public class ExplosionEntityModel extends GeoModel<ExplosionEntity> {
    @Override
    public Identifier getAnimationResource(ExplosionEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "explosion_low");
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "explosion_low");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/explosion.png");
    }
}
