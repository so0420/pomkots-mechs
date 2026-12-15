package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.BaseBossEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.Pmb07Entity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.Pmb99Entity;
import net.minecraft.resources.Identifier;
import com.geckolib.model.GeoModel;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.PomkotsGeoTickets;
import org.jspecify.annotations.Nullable;
import com.geckolib.renderer.base.GeoRenderState;

public class Pmb99EntityModel extends GeoModel<Pmb99Entity> {
    @Override
    public Identifier getAnimationResource(Pmb99Entity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "pmb99");
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "pmb99");
    }

    @Override
    public void addAdditionalStateData(Pmb99Entity animatable, @Nullable Object relatedObject, GeoRenderState renderState) {
        // 26.3 port: the texture is chosen from entity state at extraction (GeckoLib 5 getters only see the render state)
        renderState.addGeckolibData(PomkotsGeoTickets.TEXTURE, chooseTexture(animatable));
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return renderState.getGeckolibData(PomkotsGeoTickets.TEXTURE);
    }

    private Identifier chooseTexture(Pmb99Entity animatable) {
        if (animatable.getAiMode() == BaseBossEntity.AI_MODE_INACTIVE) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/pmb07inactive.png");

        } else {
            if (animatable.getRiding()) {
                return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/pmb99red.png");
            } else {
                return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/pmb99.png");
            }
        }
    }
}
