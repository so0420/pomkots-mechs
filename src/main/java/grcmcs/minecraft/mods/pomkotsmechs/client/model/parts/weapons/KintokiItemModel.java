package grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.weapons;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.BasePartsItemModel;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.KintokiItem;
import net.minecraft.resources.Identifier;

public class KintokiItemModel extends BasePartsItemModel<KintokiItem> {
    @Override
    public Identifier getModelResource(KintokiItem animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/kintoki.geo.json");
    }
}
