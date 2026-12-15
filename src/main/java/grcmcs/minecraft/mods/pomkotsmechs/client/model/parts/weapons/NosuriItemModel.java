package grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.weapons;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.BasePartsItemModel;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.KawasemiItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.NosuriItem;
import net.minecraft.resources.Identifier;

public class NosuriItemModel extends BasePartsItemModel<NosuriItem> {
    @Override
    public Identifier getModelResource(NosuriItem animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/nosuri.geo.json");
    }
}
