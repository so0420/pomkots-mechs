package grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons;

import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.parts.BossPartsItemRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.equipment.action.custom.Motion;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.BossPartsItem;

/** Missile wing of PMB11. */
public class Pmb11WingItem extends MukudoriItem {
    public Pmb11WingItem(Properties properties) {
        super(properties);
    }

    @Override
    public Object newRenderer() {
        return new BossPartsItemRenderer.Weapon<Pmb11WingItem>(BossPartsItem.Series.PMB11, "pmb11wing", true, "weapon");
    }

    @Override
    public String getPartsSeriesName() {
        return "pmb11wing";
    }

    @Override
    public String getDefaultColor() {
        return BossPartsItem.Series.PMB11.color;
    }

    @Override
    public Motion getMotion() {
        return Motion.FIXED_MULTI_MISSILE;
    }
}
