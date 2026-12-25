package grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.weapons;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.BasePartsItemModel;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.ToyaItem;
import net.minecraft.resources.Identifier;

public class ToyaItemModel extends BasePartsItemModel<ToyaItem> {
    @Override
    public Identifier getModelResource(ToyaItem animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "toya");
    }

    @Override
    public Identifier getAnimationResource(ToyaItem animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "toya");
    }

    @Override
    protected String getTextureFolder() {
        return "textures/entity/parts/toya/";
    }
}
