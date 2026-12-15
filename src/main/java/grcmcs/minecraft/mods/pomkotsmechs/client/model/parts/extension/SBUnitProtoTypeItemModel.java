package grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.extension;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.BasePartsItemModel;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.BasePartsItem;
import net.minecraft.resources.Identifier;

public class SBUnitProtoTypeItemModel extends BasePartsItemModel<BasePartsItem.Extension> {
    @Override
    public Identifier getModelResource(BasePartsItem.Extension animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/protosbunit.geo.json");
    }
}
