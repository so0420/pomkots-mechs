package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.mob.Pms10Entity;
import net.minecraft.resources.Identifier;
import com.geckolib.model.GeoModel;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.PomkotsGeoTickets;
import org.jspecify.annotations.Nullable;
import com.geckolib.renderer.base.GeoRenderState;

public class Pms10EntityModel extends GeoModel<Pms10Entity> {
    @Override
    public Identifier getAnimationResource(Pms10Entity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "pms10");
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "pms10");
    }

    @Override
    public void addAdditionalStateData(Pms10Entity animatable, @Nullable Object relatedObject, GeoRenderState renderState) {
        // 26.3 port: the texture is chosen from entity state at extraction (GeckoLib 5 getters only see the render state)
        renderState.addGeckolibData(PomkotsGeoTickets.TEXTURE, chooseTexture(animatable));
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return renderState.getGeckolibData(PomkotsGeoTickets.TEXTURE);
    }

    private Identifier chooseTexture(Pms10Entity animatable) {
        if (animatable.getMode() == Pms10Entity.MODE_BLUE) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/pms01blue.png");
        } else if (animatable.getMode() == Pms10Entity.MODE_RED) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/pms01.png");
        } else {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/pms01yellow.png");
        }
    }
}
