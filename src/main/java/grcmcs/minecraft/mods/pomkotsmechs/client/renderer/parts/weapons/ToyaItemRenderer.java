package grcmcs.minecraft.mods.pomkotsmechs.client.renderer.parts.weapons;

import grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.weapons.ToyaItemModel;
import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.parts.BasePartsItemRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.ToyaItem;

public class ToyaItemRenderer extends BasePartsItemRenderer.Weapon<ToyaItem> {
    public ToyaItemRenderer() {
        super(new ToyaItemModel());
    }
}
