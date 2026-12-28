package grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons;

import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.parts.BossPartsItemRenderer;

/** Large-bore hand cannon. */
public class Pmb11CannonItem extends KagamiItem {
    public Pmb11CannonItem(Properties properties) {
        super(properties);
    }

    @Override
    public Object newRenderer() {
        return new BossPartsItemRenderer.Weapon<Pmb11CannonItem>("pmb11cannon", "weapon");
    }

    @Override
    public String getPartsSeriesName() {
        return "pmb11cannon";
    }

    @Override
    public String getDefaultColor() {
        return "rusty";
    }

    @Override
    protected float muzzleDistance() {
        return 5.1F;
    }

    @Override
    public ShoulderStowTransform getShoulderStowTransform(AttachSide side) {
        return new ShoulderStowTransform(0, 0, 16, 45, 0, 0);
    }
}
