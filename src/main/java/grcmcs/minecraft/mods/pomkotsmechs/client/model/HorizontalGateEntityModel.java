package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.misc.HorizontalGateEntity;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.model.GeoModel;

public final class HorizontalGateEntityModel extends GeoModel<HorizontalGateEntity> {
    @Override public Identifier getAnimationResource(HorizontalGateEntity entity) {
        return PomkotsMechs.id("animations/gate_horizontal.animation.json");
    }
    @Override public Identifier getModelResource(HorizontalGateEntity entity) {
        return PomkotsMechs.id("geo/gate_horizontal.geo.json");
    }
    @Override public Identifier getTextureResource(HorizontalGateEntity entity) {
        return PomkotsMechs.id("textures/entity/elevator_large.png");
    }
}
