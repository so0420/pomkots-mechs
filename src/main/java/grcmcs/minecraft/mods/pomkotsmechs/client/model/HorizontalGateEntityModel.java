package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.misc.HorizontalGateEntity;
import net.minecraft.resources.Identifier;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;

public final class HorizontalGateEntityModel extends GeoModel<HorizontalGateEntity> {
    @Override public Identifier getAnimationResource(HorizontalGateEntity entity) {
        return PomkotsMechs.id("gate_horizontal");
    }
    @Override public Identifier getModelResource(GeoRenderState renderState) {
        return PomkotsMechs.id("gate_horizontal");
    }
    @Override public Identifier getTextureResource(GeoRenderState renderState) {
        return PomkotsMechs.id("textures/entity/elevator_large.png");
    }
}
