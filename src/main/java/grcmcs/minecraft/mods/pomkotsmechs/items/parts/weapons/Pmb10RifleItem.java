package grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons;

import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.parts.BossPartsItemRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.BossPartsItem;

/** Rifle of PMB10, held in the hand. */
public class Pmb10RifleItem extends ShakujiItem {
    public Pmb10RifleItem(Properties properties) {
        super(properties);
    }

    @Override
    public Object newRenderer() {
        return new BossPartsItemRenderer.Weapon<Pmb10RifleItem>(BossPartsItem.Series.PMB10, "pmb10rifle", false, "weapon");
    }

    @Override
    public String getPartsSeriesName() {
        return "pmb10rifle";
    }

    @Override
    public String getDefaultColor() {
        return BossPartsItem.Series.PMB10.color;
    }
}
