package grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.particles.ParticleUtil;
import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.parts.weapons.KasumiItemRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.config.BattleBalance;
import grcmcs.minecraft.mods.pomkotsmechs.entity.npc.pilot.ai.WeaponAIProfile;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.custom.BulletMachineEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.custom.PomkotsCustomThrowableProjectile;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.equipment.action.custom.ActionWeapon;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.equipment.action.custom.Motion;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.BasePartsItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.magazine.MagazineGatlingItem;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.SingletonGeoAnimatable;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;

public class KasumiItem extends BasePartsItem.WeaponArm {
    @Override public boolean usesArmPitchAiming() { return true; }

    private static String spinKey(ActionWeapon.WeaponMechInterface mech) {
        return "kasumi_spin_" + mech.getWeaponItemSlot();
    }

    private static String fireKey(ActionWeapon.WeaponMechInterface mech) {
        return "kasumi_fire_" + mech.getWeaponItemSlot();
    }

    public KasumiItem(Properties properties) {
        super(properties);
        SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }

    @Override
    public Object newRenderer() {
        return new KasumiItemRenderer();
    }

    /** Blocks from the shoulder to the muzzle of the raised gun. */
    protected float muzzleDistance() {
        return 5F;
    }

    public void tickWeaponInAction(ActionWeapon.WeaponMechInterface mechInterface, int tick, boolean isOnFire) {
        var world = mechInterface.getWorld();

        if (tick == 0 && world.isClientSide()) {
            mechInterface.startSpinUpLoopSound(spinKey(mechInterface), PomkotsMechs.SE_GATLING_SPIN.get(), Motion.SPIN_UP_TICKS);
        }

        if (isOnFire) {
            if (!mechInterface.consumeAmmo(1)) {
                if (world.isClientSide()) {
                    mechInterface.stopLoopSound(fireKey(mechInterface));
                }
                return;
            }

            if (!world.isClientSide()) {
                BulletMachineEntity be = new BulletMachineEntity(
                        PomkotsMechs.BULLET_MACHINE_LARGE.get(), world,
                        mechInterface.getMechEntity(),
                        mechInterface.applySkillDamageModifier(this.getDamage(mechInterface.getItemStack()), this.getWeaponCategory())
                );

                var offset = mechInterface.getOffset();

                // オフセット位置から大体の銃口の座標を決める（モデル位置からとるとクラサバ同期がめんどい…）
                var muzzlPos = new Vec3(1.8 * mechInterface.isRight(), 3.0F, muzzleDistance());
                muzzlPos = mechInterface.getAimAdjustedMuzzleOffset(muzzlPos,
                        new Vec3(1.8 * mechInterface.isRight(), 3.0F, 0.0F));
                be.setPos(offset.add(muzzlPos));

                float[] angle = mechInterface.getShootingAngle(be, true);

                be.shootFromRotation(be, angle[0], angle[1], mechInterface.getFallFlyingTicks(), 6, 2F);

                world.addFreshEntity(be);
            } else {

                ParticleUtil.spawnAttachedMuzzleFlash(
                        (ClientLevel) world,
                        mechInterface.getMechEntity(),
                        mechInterface.getAttachPoint(),
                        12.0D,
                        mechInterface.getAimAdjustedLocalMuzzleOffset(
                                new Vec3(1.8 * mechInterface.isRight(), 3.0F, muzzleDistance()),
                                new Vec3(1.8 * mechInterface.isRight(), 3.0F, 0.0F))
                );
                // keeps playing: starting a loop that is already running does nothing
                mechInterface.startLoopSound(fireKey(mechInterface), PomkotsMechs.SE_GATLING_FIRE.get());
            }
        }
    }

    @Override
    public PomkotsCustomThrowableProjectile.RangeCategory getCurrentRange(int distance) {
        return BulletMachineEntity.calcRangeCategoryStatic(distance);
    }

    @Override
    public void startUsing(ActionWeapon.WeaponMechInterface context) {
        if (context.useWeaponMotion() && !context.getWorld().isClientSide() && context.getPlayer() != null && context.getItemStack() != null) {
            triggerAnim(context.getPlayer(), GeoItem.getOrAssignId(context.getItemStack(), (ServerLevel) context.getWorld()), "Activation", "use");
        }
    }

    @Override
    public void endUsing(ActionWeapon.WeaponMechInterface context) {
        if (context.getWorld().isClientSide()) {
            context.stopLoopSound(spinKey(context));
            context.stopLoopSound(fireKey(context));
        } else if (context.getPlayer() != null && context.getItemStack() != null) {
            triggerAnim(context.getPlayer(), GeoItem.getOrAssignId(context.getItemStack(), (ServerLevel) context.getWorld()), "Activation", "stop");
        }
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity ent, @Nullable EquipmentSlot slot) {
        super.inventoryTick(stack, level, ent, slot);

        if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
            GeoItem.getOrAssignId(stack, serverLevel);
        }
    }

    @Override
    public boolean isMatchAmmo(Magazine mag) {
        return mag instanceof MagazineGatlingItem;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("Activation", 0, state -> PlayState.STOP)
                .triggerableAnim("use", RawAnimation.begin()
                        .thenPlay("animation.weapon.spinup").thenLoop("animation.weapon.use"))
                .triggerableAnim("stop", RawAnimation.begin().thenPlay("animation.weapon.idle"))
        );
    }

    @Override
    public WeaponAttachPoint getWeaponAttachPoint() {
        return WeaponAttachPoint.ATTACH_POINT_ARM;
    }

    @Override
    public WeaponCategory getWeaponCategory() {
        return WeaponCategory.MACHINE_GUN;
    }

    @Override
    public Motion getMotion() {
        return Motion.SPIN_UP_GATLING_GUN;
    }

    /** 150 rounds from the 60-round gatling magazine: ten seconds of fire at the higher rate. */
    @Override
    public int adjustMagazineCapacity(int bulletsPerMagazine) {
        return bulletsPerMagazine * 5 / 2;
    }

    @Override
    public WeaponAIProfile adjustAIProfile(WeaponAIProfile profile) {
        // AI pilots hold the key for the spin-up on top of the usual burst
        return new WeaponAIProfile(profile.minRange(), profile.maxRange(), profile.maxFireRange(), profile.burstFire(),
                profile.burstDuration() + Motion.SPIN_UP_TICKS, profile.minFireDelay(), profile.maxFireDelay());
    }

    @Override
    public int getCoolTime() {
        return 20;
    }

    @Override
    public String getPartsSeriesName() {
        return "kasumi";
    }
}
