package grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.weapons;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.BasePartsItemModel;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.AmagiItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.KagenobuItem;
import net.minecraft.resources.Identifier;

public class AmagiItemModel extends BasePartsItemModel<AmagiItem> {
    @Override
    public Identifier getModelResource(AmagiItem animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/amagi.geo.json");
    }

    @Override
    public Identifier getAnimationResource(AmagiItem animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/amagi.animation.json");
    }
}
