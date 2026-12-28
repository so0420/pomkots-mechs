package grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons;

import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.parts.BossPartsItemRenderer;

/** Camouflaged rail rifle of PMB13: fires beams, needs energy instead of magazines. */
public class Pmb13RifleItem extends MashuItem {
    public Pmb13RifleItem(Properties properties) {
        super(properties);
    }

    @Override
    public Object newRenderer() {
        return new BossPartsItemRenderer.Weapon<Pmb13RifleItem>("pmb13rifle", "weapon");
    }

    @Override
    public String getPartsSeriesName() {
        return "pmb13rifle";
    }

    @Override
    public String getDefaultColor() {
        return "gray";
    }

    @Override
    protected float muzzleDistance() {
        return 7.4F;
    }
}
