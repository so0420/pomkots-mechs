package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.misc.LargeElevatorEntity;
import net.minecraft.resources.Identifier;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;

public final class LargeElevatorEntityModel extends GeoModel<LargeElevatorEntity> {
    @Override
    public Identifier getAnimationResource(LargeElevatorEntity entity) {
        return PomkotsMechs.id("elevator_large");
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return PomkotsMechs.id("elevator_large");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return PomkotsMechs.id("textures/entity/elevator_large.png");
    }
}
