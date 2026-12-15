package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.misc.GenericElevatorEntity;
import net.minecraft.resources.Identifier;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;

public final class GenericElevatorEntityModel extends GeoModel<GenericElevatorEntity> {
    @Override
    public Identifier getAnimationResource(GenericElevatorEntity animatable) {
        return PomkotsMechs.id("elevator");
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return PomkotsMechs.id("elevator");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return PomkotsMechs.id("textures/entity/pms01.png");
    }
}
