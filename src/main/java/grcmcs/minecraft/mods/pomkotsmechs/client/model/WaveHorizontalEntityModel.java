package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.SlashEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.WaveHorizontalEntity;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class WaveHorizontalEntityModel extends GeoModel<WaveHorizontalEntity> {
    @Override
    public Identifier getAnimationResource(WaveHorizontalEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/wave_h.animation.json");
    }

    @Override
    public Identifier getModelResource(WaveHorizontalEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/wave_h.geo.json");
    }

    @Override
    public Identifier getTextureResource(WaveHorizontalEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/wave.png");
    }
}
