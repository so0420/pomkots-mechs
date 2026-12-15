package grcmcs.minecraft.mods.pomkotsmechs.client.model.projectile;

import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.custom.MissilePodEntity;
import net.minecraft.resources.Identifier;

public class MissilePodEntityModel extends GeoModel<MissilePodEntity> {
    @Override
    public Identifier getAnimationResource(MissilePodEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "projectile/missilepod");
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "projectile/missilepod");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/pmb02.png");
    }
}
