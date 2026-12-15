package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.custom.ReusableLaserEntity;
import net.minecraft.resources.Identifier;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;

public final class ReusableLaserEntityModel extends GeoModel<ReusableLaserEntity> {
    @Override public Identifier getModelResource(GeoRenderState renderState) {
        return PomkotsMechs.id("reusable_laser");
    }

    @Override public Identifier getTextureResource(GeoRenderState renderState) {
        return PomkotsMechs.id("textures/entity/effects/reusable_laser.png");
    }

    @Override public Identifier getAnimationResource(ReusableLaserEntity entity) {
        return PomkotsMechs.id("reusable_laser");
    }
}
