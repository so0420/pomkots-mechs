package grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.weapons;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.BasePartsItemModel;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.KagenobuItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.KasumiItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.ShakujiItem;
import net.minecraft.resources.Identifier;

public class KasumiItemModel extends BasePartsItemModel<KasumiItem> {
    @Override
    public Identifier getModelResource(KasumiItem animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/kasumi.geo.json");
    }

    @Override
    public Identifier getAnimationResource(KasumiItem animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/kasumi.animation.json");
    }
}
