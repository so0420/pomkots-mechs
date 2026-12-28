package grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons;

import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.parts.BossPartsItemRenderer;

/** Gatling gun with a shield, held in the hand; spins up like the Kasumi. */
public class Pmb11GatlingItem extends KasumiItem {
    public Pmb11GatlingItem(Properties properties) {
        super(properties);
    }

    @Override
    public Object newRenderer() {
        return new BossPartsItemRenderer.Weapon<Pmb11GatlingItem>("pmb11gatling", "pmb11gatling");
    }

    @Override
    public String getPartsSeriesName() {
        return "pmb11gatling";
    }

    @Override
    public String getDefaultColor() {
        return "rusty";
    }

    @Override
    protected float muzzleDistance() {
        return 7.6F;
    }

    @Override
    public WeaponAttachPoint getWeaponAttachPoint() {
        return WeaponAttachPoint.ATTACH_POINT_HAND;
    }

    @Override
    public ShoulderStowTransform getShoulderStowTransform(AttachSide side) {
        return new ShoulderStowTransform(0, 0, 4, 0, 0, 0);
    }
}
