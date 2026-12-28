package grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons;

import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.parts.BossPartsItemRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.equipment.action.custom.Motion;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.BossPartsItem;

/** Missile rack of PMB10. */
public class Pmb10MissileItem extends KawasemiItem {
    public Pmb10MissileItem(Properties properties) {
        super(properties);
    }

    @Override
    public Object newRenderer() {
        return new BossPartsItemRenderer.Weapon<Pmb10MissileItem>(BossPartsItem.Series.PMB10, "pmb10missile", true, "weapon");
    }

    @Override
    public String getPartsSeriesName() {
        return "pmb10missile";
    }

    @Override
    public String getDefaultColor() {
        return BossPartsItem.Series.PMB10.color;
    }

    @Override
    public Motion getMotion() {
        return Motion.FIXED_MULTI_MISSILE;
    }
}
