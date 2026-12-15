package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.misc.GenericElevatorEntity;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.model.GeoModel;

public final class GenericElevatorEntityModel extends GeoModel<GenericElevatorEntity> {
    @Override
    public Identifier getAnimationResource(GenericElevatorEntity animatable) {
        return PomkotsMechs.id("elevator");
    }

    @Override
    public Identifier getModelResource(GenericElevatorEntity animatable) {
        return PomkotsMechs.id("elevator");
    }

    @Override
    public Identifier getTextureResource(GenericElevatorEntity animatable) {
        return PomkotsMechs.id("textures/entity/pms01.png");
    }
}
