package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.PolyMeshModels;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.PomkotsGeoTickets;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.BaseBossEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.HumanoidBossEntity;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/** Model of the polygon-built bosses: all assets are named after the machine. */
public class HumanoidBossModel<T extends HumanoidBossEntity> extends GeoModel<T> {
    private final String name;
    private final Identifier texture;
    private final Identifier inactiveTexture;

    public HumanoidBossModel(String name) {
        this.name = name;
        this.texture = PomkotsMechs.id("textures/entity/" + name + ".png");
        this.inactiveTexture = PomkotsMechs.id("textures/entity/" + name + "inactive.png");
    }

    @Override
    public Identifier getAnimationResource(T animatable) {
        return PomkotsMechs.id(name);
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return PomkotsMechs.id(name);
    }

    @Override
    public BakedGeoModel getBakedModel(Identifier location) {
        return PolyMeshModels.attach(super.getBakedModel(location), name);
    }

    @Override
    public void addAdditionalStateData(T animatable, @Nullable Object relatedObject, GeoRenderState renderState) {
        renderState.addGeckolibData(PomkotsGeoTickets.TEXTURE,
                animatable.getAiMode() == BaseBossEntity.AI_MODE_INACTIVE ? inactiveTexture : texture);
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return renderState.getGeckolibData(PomkotsGeoTickets.TEXTURE);
    }
}
