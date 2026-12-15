package grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.weapons;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.BasePartsItemModel;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.KasumiItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.SuwaItem;
import net.minecraft.resources.Identifier;

public class SuwaItemModel extends BasePartsItemModel<SuwaItem> {
    @Override
    public Identifier getModelResource(SuwaItem animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/suwa.geo.json");
    }

    @Override
    public Identifier getAnimationResource(SuwaItem animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/suwa.animation.json");
    }
}
