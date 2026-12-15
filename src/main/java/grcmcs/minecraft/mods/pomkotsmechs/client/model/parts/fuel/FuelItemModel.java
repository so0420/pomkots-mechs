package grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.fuel;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.BasePartsItemModel;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.BasePartsItem;
import net.minecraft.resources.Identifier;

public class FuelItemModel extends BasePartsItemModel<BasePartsItem.Fuel> {
    @Override
    public Identifier getModelResource(BasePartsItem.Fuel animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/pellet.geo.json");
    }
}
