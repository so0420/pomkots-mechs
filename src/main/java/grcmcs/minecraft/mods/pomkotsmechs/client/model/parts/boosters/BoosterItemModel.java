package grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.boosters;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.BasePartsItemModel;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.BasePartsItem;
import net.minecraft.resources.Identifier;

public class BoosterItemModel extends BasePartsItemModel<BasePartsItem.Booster> {
    @Override
    public Identifier getModelResource(BasePartsItem.Booster animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/" + animatable.getPartsSeriesName() + ".geo.json");
    }
}
