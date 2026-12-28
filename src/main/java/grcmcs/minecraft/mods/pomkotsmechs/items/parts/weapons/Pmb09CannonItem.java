package grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons;

import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.parts.BossPartsItemRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.equipment.action.custom.Motion;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.BossPartsItem;

/** Twin cannon of PMB09: a Biwa that stands upright and tips forward to fire. */
public class Pmb09CannonItem extends BiwaItem {
    public Pmb09CannonItem(Properties properties) {
        super(properties);
    }

    @Override
    public Object newRenderer() {
        return new BossPartsItemRenderer.Weapon<Pmb09CannonItem>(BossPartsItem.Series.PMB09, "pmb09cannon", true, "pmb09cannon");
    }

    @Override
    public String getPartsSeriesName() {
        return "pmb09cannon";
    }

    @Override
    public String getDefaultColor() {
        return BossPartsItem.Series.PMB09.color;
    }

    @Override
    public Motion getMotion() {
        return Motion.UPRIGHT_GRENADE;
    }

    @Override
    public FlightRenderTransform getFlightRenderTransform(AttachSide side) {
        return FlightRenderTransform.IDENTITY;
    }
}
