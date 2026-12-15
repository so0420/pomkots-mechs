package grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.weapons;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.BasePartsItemModel;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.KagenobuItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.TsurugiItem;
import net.minecraft.resources.Identifier;

public class KagenobuItemModel extends BasePartsItemModel<KagenobuItem> {
    @Override
    public Identifier getModelResource(KagenobuItem animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/kagenobu.geo.json");
    }

    @Override
    public Identifier getAnimationResource(KagenobuItem animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/kagenobu.animation.json");
    }
}
