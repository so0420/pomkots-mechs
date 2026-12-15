package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.KujiraEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.PresentBoxEntity;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class PresentBoxEntityModel extends GeoModel<PresentBoxEntity> {
    @Override
    public Identifier getAnimationResource(PresentBoxEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "presentbox");
    }

    @Override
    public Identifier getModelResource(PresentBoxEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "presentbox");
    }

    @Override
    public Identifier getTextureResource(PresentBoxEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/presentbox.png");
    }
}
