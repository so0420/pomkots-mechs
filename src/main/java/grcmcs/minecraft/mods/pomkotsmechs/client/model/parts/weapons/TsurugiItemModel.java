package grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.weapons;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.BasePartsItemModel;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.JinbaItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.KagenobuItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.TsurugiItem;
import net.minecraft.resources.Identifier;

public class TsurugiItemModel extends BasePartsItemModel<TsurugiItem> {
    @Override
    public Identifier getModelResource(TsurugiItem animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/tsurugi.geo.json");
    }

    @Override
    public Identifier getAnimationResource(TsurugiItem animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/tsurugi.animation.json");
    }
}
