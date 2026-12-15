package grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.weapons;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.BasePartsItemModel;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.KutaraItem;
import net.minecraft.resources.Identifier;

public class KutaraItemModel extends BasePartsItemModel<KutaraItem> {
    @Override
    public Identifier getModelResource(KutaraItem animatable) {
        return PomkotsMechs.id("kutara");
    }

    @Override
    public Identifier getAnimationResource(KutaraItem animatable) {
        return PomkotsMechs.id("kutara");
    }
}
