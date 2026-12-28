package grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons;

import com.geckolib.animatable.manager.AnimatableManager;
import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.parts.BossPartsItemRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.equipment.action.custom.ActionWeapon;

/** Double-ended sword. Unlike the Tsurugi it does not fold away, so it has no animation of its own. */
public class Pmb12BladeItem extends TsurugiItem {
    public Pmb12BladeItem(Properties properties) {
        super(properties);
    }

    @Override
    public Object newRenderer() {
        return new BossPartsItemRenderer.Weapon<Pmb12BladeItem>("pmb12blade", "weapon");
    }

    @Override
    public String getPartsSeriesName() {
        return "pmb12blade";
    }

    @Override
    public String getDefaultColor() {
        return "darkgray";
    }

    @Override
    public WeaponAttachPoint getWeaponAttachPoint() {
        return WeaponAttachPoint.ATTACH_POINT_HAND;
    }

    @Override
    public void startUsing(ActionWeapon.WeaponMechInterface mechInterface) {
    }

    @Override
    public void endUsing(ActionWeapon.WeaponMechInterface mechInterface) {
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }

    @Override
    public ShoulderStowTransform getShoulderStowTransform(AttachSide side) {
        return new ShoulderStowTransform(0, 0, 4, 0, 0, 0);
    }
}
