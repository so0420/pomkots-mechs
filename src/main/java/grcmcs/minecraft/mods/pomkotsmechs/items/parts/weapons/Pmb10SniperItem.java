package grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons;

import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.parts.BossPartsItemRenderer;

/** Sniper cannon with a shield: one heavy shot at a time. */
public class Pmb10SniperItem extends ShakujiItem {
    public Pmb10SniperItem(Properties properties) {
        super(properties);
    }

    @Override
    public Object newRenderer() {
        return new BossPartsItemRenderer.Weapon<Pmb10SniperItem>("pmb10sniper", "weapon");
    }

    @Override
    public String getPartsSeriesName() {
        return "pmb10sniper";
    }

    @Override
    public String getDefaultColor() {
        return "darkgray";
    }

    @Override
    protected float muzzleDistance() {
        return 7F;
    }

    @Override
    public int getCoolTime() {
        return 80;
    }

    @Override
    public ShoulderStowTransform getShoulderStowTransform(AttachSide side) {
        return new ShoulderStowTransform(0, 0, 4, 0, 0, 0);
    }
}
