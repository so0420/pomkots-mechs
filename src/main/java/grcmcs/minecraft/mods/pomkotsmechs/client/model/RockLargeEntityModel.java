package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.RockLargeEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.RockSmallEntity;
import net.minecraft.resources.Identifier;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;

public class RockLargeEntityModel extends GeoModel<RockLargeEntity> {
    @Override
    public Identifier getAnimationResource(RockLargeEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "rocklarge");
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "rocklarge");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/rock.png");
    }
}
