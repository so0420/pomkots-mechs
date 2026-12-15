package grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.weapons;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.BasePartsItemModel;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.DaigomaruItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.ShoutouItem;
import net.minecraft.resources.Identifier;

public class ShoutouItemModel extends BasePartsItemModel<ShoutouItem> {
    @Override
    public Identifier getModelResource(ShoutouItem animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/shoutou.geo.json");
    }
}
