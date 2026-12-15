package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.SlashEntity;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class SlashEntityModel extends GeoModel<SlashEntity> {
    @Override
    public Identifier getAnimationResource(SlashEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "slash");
    }

    @Override
    public Identifier getModelResource(SlashEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "slash");
    }

    @Override
    public Identifier getTextureResource(SlashEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/slash.png");
    }
}
