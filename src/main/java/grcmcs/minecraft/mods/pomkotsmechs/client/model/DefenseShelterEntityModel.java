package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.event.DefenseShelterEntity;
import net.minecraft.resources.Identifier;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;

public class DefenseShelterEntityModel extends GeoModel<DefenseShelterEntity> {
    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "defense_shelter");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/defense_shelter.png");
    }

    @Override
    public Identifier getAnimationResource(DefenseShelterEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "defense_shelter");
    }
}
