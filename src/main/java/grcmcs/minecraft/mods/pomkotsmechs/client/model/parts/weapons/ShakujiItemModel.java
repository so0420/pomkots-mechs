package grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.weapons;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.BasePartsItemModel;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.ShakujiItem;
import net.minecraft.resources.Identifier;

public class ShakujiItemModel extends BasePartsItemModel<ShakujiItem> {
    @Override
    public Identifier getModelResource(ShakujiItem animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/shakuji.geo.json");
    }
}
