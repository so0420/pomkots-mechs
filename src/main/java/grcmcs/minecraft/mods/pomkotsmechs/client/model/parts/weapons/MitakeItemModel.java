package grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.weapons;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.BasePartsItemModel;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.MashuItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.MitakeItem;
import net.minecraft.resources.Identifier;

public class MitakeItemModel extends BasePartsItemModel<MitakeItem> {
    @Override
    public Identifier getModelResource(MitakeItem animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/mitake.geo.json");
    }
}
