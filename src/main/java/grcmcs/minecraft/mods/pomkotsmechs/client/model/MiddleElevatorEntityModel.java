package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.misc.MiddleElevatorEntity;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.model.GeoModel;

public final class MiddleElevatorEntityModel extends GeoModel<MiddleElevatorEntity> {
    @Override
    public Identifier getAnimationResource(MiddleElevatorEntity entity) {
        return PomkotsMechs.id("elevator_middle");
    }
    @Override
    public Identifier getModelResource(MiddleElevatorEntity entity) {
        return PomkotsMechs.id("elevator_middle");
    }
    @Override
    public Identifier getTextureResource(MiddleElevatorEntity entity) {
        return PomkotsMechs.id("textures/entity/elevator_large.png");
    }
}
