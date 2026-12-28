package grcmcs.minecraft.mods.pomkotsmechs.client.model.parts;

import com.geckolib.cache.model.BakedGeoModel;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.PolyMeshModels;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.BasePartsItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.BossPartsItem;
import net.minecraft.resources.Identifier;

/** Polygon model of a boss part or weapon. Weapons may differ by side: "(name)" on the right, "(name)_left" on the left. */
public class BossPartsItemModel<T extends BasePartsItem> extends BasePartsItemModel<T> {
    private final String name;
    private final String textureFolder;
    private final boolean sided;
    private final String animation;

    public BossPartsItemModel(BossPartsItem.Series series, String piece) {
        this(series.textureFolder(), series.id + piece, false, "weapon");
    }

    public BossPartsItemModel(String textureFolder, String name, boolean sided, String animation) {
        this.name = name;
        this.textureFolder = textureFolder;
        this.sided = sided;
        this.animation = animation;
    }

    @Override
    protected String getTextureFolder() {
        return textureFolder;
    }

    @Override
    public Identifier getModelResource(T animatable) {
        return PomkotsMechs.id(sided && animatable.getSide() == BasePartsItem.AttachSide.LEFT ? name + "_left" : name);
    }

    @Override
    public Identifier getAnimationResource(T animatable) {
        return PomkotsMechs.id(animation);
    }

    @Override
    public BakedGeoModel getBakedModel(Identifier location) {
        return PolyMeshModels.attach(super.getBakedModel(location), location.getPath());
    }
}
