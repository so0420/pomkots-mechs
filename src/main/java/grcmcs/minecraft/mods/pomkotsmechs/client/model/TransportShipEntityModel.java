package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.event.TransportShipEntity;
import net.minecraft.resources.Identifier;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;

public class TransportShipEntityModel extends GeoModel<TransportShipEntity> {
    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return PomkotsMechs.id("transport_ship");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return PomkotsMechs.id("textures/entity/transport_ship.png");
    }

    @Override
    public Identifier getAnimationResource(TransportShipEntity animatable) {
        return PomkotsMechs.id("transport_ship");
    }
}
