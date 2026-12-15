package grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.weapons;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.BasePartsItemModel;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.JinbaItem;
import net.minecraft.resources.Identifier;

public class JinbaItemModel extends BasePartsItemModel<JinbaItem> {
    @Override
    public Identifier getModelResource(JinbaItem animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/jinba.geo.json");
    }

    @Override
    public Identifier getAnimationResource(JinbaItem animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/jinba.animation.json");
    }
}
