package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.block.PersonalPomkotsCubeBlockEntity;
import net.minecraft.resources.Identifier;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;

public class PersonalPomkotsCubeModel extends GeoModel<PersonalPomkotsCubeBlockEntity> {
    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "pomkotscube");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/block/personal_pomkots_cube.png");
    }

    @Override
    public Identifier getAnimationResource(PersonalPomkotsCubeBlockEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "pomkotscube");
    }
}
