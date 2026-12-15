package grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.extension;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.BasePartsItemModel;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.BasePartsItem;
import net.minecraft.resources.Identifier;

public class GliderUnitItemModel extends BasePartsItemModel<BasePartsItem.Extension> {
    @Override
    public Identifier getModelResource(BasePartsItem.Extension animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/gliderunit.geo.json");
    }

    @Override
    public Identifier getAnimationResource(BasePartsItem.Extension animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/gliderunit.animation.json");
    }
}
