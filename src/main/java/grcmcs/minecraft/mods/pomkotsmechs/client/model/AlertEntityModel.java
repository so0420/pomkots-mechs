package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.custom.AlertEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.custom.AlertRedEntity;
import net.minecraft.resources.Identifier;
import com.geckolib.model.GeoModel;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.PomkotsGeoTickets;
import org.jspecify.annotations.Nullable;
import com.geckolib.renderer.base.GeoRenderState;

public class AlertEntityModel extends GeoModel<AlertEntity> {
    @Override
    public Identifier getAnimationResource(AlertEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "alert");
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "alert");
    }

    @Override
    public void addAdditionalStateData(AlertEntity animatable, @Nullable Object relatedObject, GeoRenderState renderState) {
        // 26.3 port: the texture is chosen from entity state at extraction (GeckoLib 5 getters only see the render state)
        renderState.addGeckolibData(PomkotsGeoTickets.TEXTURE, chooseTexture(animatable));
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return renderState.getGeckolibData(PomkotsGeoTickets.TEXTURE);
    }

    private Identifier chooseTexture(AlertEntity animatable) {
        if (animatable instanceof AlertRedEntity) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/alertred.png");
        } else {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/alert.png");
        }
    }
}
