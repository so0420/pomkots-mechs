package grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.weapons;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.BasePartsItemModel;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.KagamiItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.ShakujiItem;
import net.minecraft.resources.Identifier;

public class KagamiItemModel extends BasePartsItemModel<KagamiItem> {
    @Override
    public Identifier getModelResource(KagamiItem animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/kagami.geo.json");
    }
}
