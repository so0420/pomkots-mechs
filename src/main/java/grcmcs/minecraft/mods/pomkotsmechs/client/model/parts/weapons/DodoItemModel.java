package grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.weapons;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.BasePartsItemModel;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.BiwaItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.DodoItem;
import net.minecraft.resources.Identifier;

public class DodoItemModel extends BasePartsItemModel<DodoItem> {
    @Override
    public Identifier getModelResource(DodoItem animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/dodo.geo.json");
    }

    @Override
    public Identifier getAnimationResource(DodoItem animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/dodo.animation.json");
    }
}
