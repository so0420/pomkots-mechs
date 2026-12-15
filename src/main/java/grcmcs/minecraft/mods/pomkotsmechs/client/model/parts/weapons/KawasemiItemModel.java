package grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.weapons;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.BasePartsItemModel;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.BiwaItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.KawasemiItem;
import net.minecraft.resources.Identifier;

public class KawasemiItemModel extends BasePartsItemModel<KawasemiItem> {
    @Override
    public Identifier getModelResource(KawasemiItem animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/kawasemi.geo.json");
    }
}
