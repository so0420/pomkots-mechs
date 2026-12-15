package grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.weapons;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.BasePartsItemModel;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.SenzokuItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.ShakujiItem;
import net.minecraft.resources.Identifier;

public class SenzokuItemModel extends BasePartsItemModel<SenzokuItem> {
    @Override
    public Identifier getModelResource(SenzokuItem animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/senzoku.geo.json");
    }
}
