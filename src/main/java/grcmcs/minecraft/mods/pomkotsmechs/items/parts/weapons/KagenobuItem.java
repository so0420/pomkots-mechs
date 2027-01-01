package grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.parts.weapons.KagenobuItemRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.config.BattleBalance;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.BossHitBoxEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.Pmvc01Entity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.equipment.action.custom.ActionWeapon;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.equipment.action.custom.Motion;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.BasePartsItem;
import grcmcs.minecraft.mods.pomkotsmechs.client.particles.ParticleUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.SingletonGeoAnimatable;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;

public class KagenobuItem extends BasePartsItem.WeaponArm {
    private static final MeleeTrail TRAIL = new MeleeTrail(new Vec3(-10, -27, 0), new Vec3(10, -27, 0));

    public KagenobuItem(Properties properties) {
        super(properties);
        SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }

    /** Reach of a tap, in blocks. */
    public static final float RANGE_TAP = 15F;
    /** Reach of a charged strike, in blocks. */
    public static final float RANGE_CHARGED = 25F;
    /** Ticks the key has to be held for a charged strike (2.5 seconds). */
    public static final int CHARGE_TICKS = 50;
    public static final float CHARGED_DAMAGE_MODIFIER = 1.5F;

    public void tickWeaponInAction(ActionWeapon.WeaponMechInterface mechInterface, int tick, boolean isOnFire) {
        var world = mechInterface.getWorld();

        if (mechInterface.isCharging() && tick == CHARGE_TICKS && world.isClientSide()) {
            // the pile locks: tells the pilot that releasing now gives the charged strike
            mechInterface.playSoundEffect(PomkotsMechs.SE_GASHAN.get());
            ParticleUtil.addSparkParticlesSmall(localToWorld(mechInterface, 2.5 * mechInterface.isRight(), 3.5, 1.5), world);
        }

        // The pile animation starts at the release so that it is fully out on the hit five ticks later.
        if (mechInterface.isOnRelease() && mechInterface.useWeaponMotion() && !world.isClientSide()
                && mechInterface.getPlayer() != null && mechInterface.getItemStack() != null) {
            triggerAnim(mechInterface.getPlayer(), GeoItem.getOrAssignId(mechInterface.getItemStack(), (ServerLevel) world), "Activation", "fire");
        }

        if (isOnFire) {
            // CHARGE motions hit getChargeFireDelay() ticks after the release
            boolean charged = tick - Motion.PILE_BUNKER.getChargeFireDelay() >= CHARGE_TICKS;
            float range = charged ? RANGE_CHARGED : RANGE_TAP;

            Entity driver = mechInterface.getDrivingPassenger();
            var kbVel = new Vec3(0, 0, -1F).yRot((float) Math.toRadians((-1.0) * mechInterface.getYRot()));
            var damage = mechInterface.applySkillDamageModifier(this.getDamage(mechInterface.getItemStack()), this.getWeaponCategory());
            if (charged) {
                damage *= CHARGED_DAMAGE_MODIFIER;
            }
            boolean hitAny = false;

            // everything that could reach the strike box whichever way the mech faces; isInStrikeBox does the real test
            var searchBox = new AABB(mechInterface.position(), mechInterface.position()).inflate(range + 8.0D, 4.0D, range + 8.0D);

            for (var ent : world.getEntities(null, searchBox)) {
                if (mechInterface.isSelf(ent) || !isInStrikeBox(mechInterface, ent, range)) {
                    continue;
                }

                if (ent instanceof LivingEntity le) {
                    hitAny = true;
                    if (!world.isClientSide()) {
                        int sbModifier = mechInterface.isSuperBoost()? 2: 1;
                        le.knockback(sbModifier * 4, sbModifier * kbVel.x, sbModifier * kbVel.z, le.damageSources().generic(), 0.0F); // PORT-NOTE(26.3): knockback() now also takes a DamageSource and damage; vanilla does not use them for the push itself.

                        DamageSource ds;
                        if (driver instanceof Player p) {
                            ds = mechInterface.damageSources().playerAttack(p);
                        } else {
                            ds = mechInterface.damageSources().generic();
                        }
                        var baseDamage = damage;

                        if (le instanceof BossHitBoxEntity hit) {
                            hit.addStunPoint(sbModifier * 50);
                        } else if (le instanceof Pmvc01Entity) {
                            baseDamage *= 1.5F;
                        }

                        le.hurt(ds, sbModifier * baseDamage);
                    } else {
                        mechInterface.addHitParticles(le);
                        spawnHitBlast(world, le.getBoundingBox().getCenter(), charged);
                    }
                }
            }

            if (world.isClientSide()) {
                mechInterface.playSoundEffect(PomkotsMechs.SE_PILEBUNKER_EVENT.get());
                spawnShockwave(mechInterface, world, range, charged);
                if (hitAny) {
                    mechInterface.playSoundEffect(PomkotsMechs.SE_EXPLOSION_EVENT.get());
                    if (charged) {
                        mechInterface.playSoundEffect(PomkotsMechs.SE_IMPACT_2.get());
                    }
                }
            }
        }
    }

    /**
     * The strike covers a box in front of the mech: across from 2 blocks on the inner side to 6.5 on the weapon side,
     * 4 up and down from the feet, and from 4 behind to the reach ahead. It is tested in the mech's own axes, so the
     * reach is the same whichever way the mech faces (a world-aligned box spanned by the two rotated corners, as used
     * before, shrinks to about half the reach on diagonals).
     */
    private static boolean isInStrikeBox(ActionWeapon.WeaponMechInterface mech, Entity ent, float range) {
        var box = ent.getBoundingBox();
        Vec3 local = box.getCenter().subtract(mech.position()).yRot((float) Math.toRadians(mech.getYRot()));
        double halfWidth = Math.max(box.getXsize(), box.getZsize()) * 0.5D;
        double halfHeight = box.getYsize() * 0.5D;
        double weaponSide = 6.5D * mech.isRight();
        double innerSide = -2.0D * mech.isRight();

        return local.x >= Math.min(weaponSide, innerSide) - halfWidth && local.x <= Math.max(weaponSide, innerSide) + halfWidth
                && local.y >= -4.0D - halfHeight && local.y <= 4.0D + halfHeight
                && local.z >= -4.0D - halfWidth && local.z <= range + halfWidth;
    }

    private static Vec3 localToWorld(ActionWeapon.WeaponMechInterface mech, double x, double y, double z) {
        return new Vec3(x, y, z).yRot((float) Math.toRadians((-1.0) * mech.getYRot())).add(mech.position());
    }

    /** Shock front running from the pile tip to the end of the reach, so the effect covers what the strike can hit. */
    private static void spawnShockwave(ActionWeapon.WeaponMechInterface mech, Level world, float range, boolean charged) {
        var random = world.getRandom();
        Vec3 forward = new Vec3(0, 0, 1).yRot((float) Math.toRadians((-1.0) * mech.getYRot()));
        var spark = charged ? PomkotsMechs.SPARK_RED.get() : PomkotsMechs.SPARK_ORANGE.get();

        for (double d = 4.0D; d <= range; d += charged ? 0.6D : 1.0D) {
            Vec3 pos = localToWorld(mech, 2.2 * mech.isRight(), 3.2, d);
            double spread = charged ? 0.5D : 0.3D;
            world.addAlwaysVisibleParticle(spark, true, pos.x, pos.y, pos.z,
                    forward.x * 0.6D + (random.nextDouble() - 0.5D) * spread,
                    (random.nextDouble() - 0.5D) * spread,
                    forward.z * 0.6D + (random.nextDouble() - 0.5D) * spread);
        }

        // ring of dust at the muzzle and a puff where the shock front ends
        Vec3 tip = localToWorld(mech, 2.2 * mech.isRight(), 3.2, 4.5);
        for (int i = 0; i < (charged ? 16 : 8); i++) {
            double a = random.nextDouble() * Math.PI * 2.0D;
            Vec3 radial = new Vec3(Math.cos(a), Math.sin(a), 0).yRot((float) Math.toRadians((-1.0) * mech.getYRot())).scale(charged ? 0.45D : 0.3D);
            world.addAlwaysVisibleParticle(ParticleTypes.POOF, true, tip.x, tip.y, tip.z, radial.x, radial.y, radial.z);
        }
        Vec3 end = localToWorld(mech, 2.2 * mech.isRight(), 3.2, range);
        world.addAlwaysVisibleParticle(ParticleTypes.EXPLOSION, true, end.x, end.y, end.z, 0, 0, 0);
    }

    /** Explosion on a struck target; the charged one is bigger but short-lived so it does not hide the view. */
    private static void spawnHitBlast(Level world, Vec3 center, boolean charged) {
        var random = world.getRandom();
        int fireballs = charged ? 14 : 6;
        double speed = charged ? 0.55D : 0.3D;
        for (int i = 0; i < fireballs; i++) {
            Vec3 v = new Vec3(random.nextDouble() - 0.5D, random.nextDouble() - 0.3D, random.nextDouble() - 0.5D).normalize().scale(speed * (0.5D + random.nextDouble()));
            world.addAlwaysVisibleParticle(PomkotsMechs.FLAME_JET.get(), true, center.x, center.y, center.z, v.x, v.y, v.z);
        }
        world.addAlwaysVisibleParticle(ParticleTypes.EXPLOSION, true, center.x, center.y, center.z, 0, 0, 0);
        ParticleUtil.addSparkParticles(center, world, charged ? 30 : 12, PomkotsMechs.SPARK_ORANGE.get());
        if (charged) {
            for (int i = 0; i < 3; i++) {
                world.addAlwaysVisibleParticle(ParticleTypes.EXPLOSION, true,
                        center.x + (random.nextDouble() - 0.5D) * 3.0D,
                        center.y + (random.nextDouble() - 0.5D) * 2.0D,
                        center.z + (random.nextDouble() - 0.5D) * 3.0D, 0, 0, 0);
            }
            ParticleUtil.addSparkParticles(center, world, 16, PomkotsMechs.SPARK_RED.get());
        }
    }

    @Override
    public void endUsing(ActionWeapon.WeaponMechInterface context) {
        if (!context.getWorld().isClientSide() && context.getPlayer() != null && context.getItemStack() != null) {
            triggerAnim(context.getPlayer(), GeoItem.getOrAssignId(context.getItemStack(), (ServerLevel) context.getWorld()), "Activation", "stop");
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("Activation", 0, state -> PlayState.STOP)
                .triggerableAnim("use", RawAnimation.begin().thenPlay("animation.weapon.use"))
                .triggerableAnim("fire", RawAnimation.begin().thenPlay("animation.weapon.fire"))
                .triggerableAnim("stop", RawAnimation.begin().thenPlay("animation.weapon.idle"))
        );
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity ent, @Nullable EquipmentSlot slot) {
        super.inventoryTick(stack, level, ent, slot);

        if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
            GeoItem.getOrAssignId(stack, serverLevel);
        }
    }

    @Override
    public KagenobuItemRenderer newRenderer() {
        return new KagenobuItemRenderer();
    }

    @Override
    public MeleeTrail getMeleeTrail() {
        return TRAIL;
    }

    @Override
    public WeaponAttachPoint getWeaponAttachPoint() {
        return WeaponAttachPoint.ATTACH_POINT_ARM;
    }

    @Override
    public WeaponCategory getWeaponCategory() {
        return WeaponCategory.MELEE;
    }

    @Override
    public Motion getMotion() {
        return Motion.PILE_BUNKER;
    }

    @Override
    public int getCoolTime() {
        return 60;
    }

    @Override
    public String getPartsSeriesName() {
        return "kagenobu";
    }
}
