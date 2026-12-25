package grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.parts.weapons.ToyaItemRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.entity.npc.pilot.ai.WeaponAIProfile;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.custom.PomkotsCustomThrowableProjectile;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.equipment.action.custom.ActionWeapon;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.equipment.action.custom.Motion;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.BasePartsItem;
import grcmcs.minecraft.mods.pomkotsmechs.util.Utils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.SingletonGeoAnimatable;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Arm flamethrower. Burns generator energy instead of magazines: while the key is held it sprays a short cone that
 * damages and ignites everything inside it (it passes through targets, but not through blocks).
 */
public class ToyaItem extends BasePartsItem.WeaponArm {
    /** Reach of the flame in blocks. */
    public static final double RANGE = 18.0D;
    /** Half angle of the cone, as a cosine (about 13 degrees). */
    private static final double CONE_COS = 0.974D;
    /** Extra radius near the muzzle so that targets hugging the mech are still hit. */
    private static final double NEAR_RADIUS = 1.6D;
    /** Energy per flame pulse (one pulse every two ticks). */
    public static final int ENERGY_COST = 6;
    public static final int BURN_SECONDS = 5;
    /** AI pilots: distance (mech to target) they try to keep, and the farthest they open fire from. */
    private static final float AI_KEEP_RANGE = 24.0F;
    private static final float AI_FIRE_RANGE = 20.0F;
    private static final int AI_BURST_TICKS = 20;

    /** Client side: loop sounds currently playing, keyed by mech id and weapon slot. */
    private static final Set<String> ACTIVE_LOOPS = ConcurrentHashMap.newKeySet();

    @Override public boolean usesArmPitchAiming() { return true; }

    public ToyaItem(Properties properties) {
        super(properties);
        SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }

    @Override
    public ToyaItemRenderer newRenderer() {
        return new ToyaItemRenderer();
    }

    private static Vec3 localMuzzle(ActionWeapon.WeaponMechInterface mech) {
        return new Vec3(1.8 * mech.isRight(), 3.0F, 5F);
    }

    private static Vec3 localMount(ActionWeapon.WeaponMechInterface mech) {
        return new Vec3(1.8 * mech.isRight(), 3.0F, 0.0F);
    }

    private static String loopKey(ActionWeapon.WeaponMechInterface mech) {
        return "toya_flame_" + mech.getWeaponItemSlot();
    }

    private static String loopId(ActionWeapon.WeaponMechInterface mech) {
        return mech.getMechEntity().getId() + ":" + loopKey(mech);
    }

    private static void stopLoop(ActionWeapon.WeaponMechInterface mech) {
        if (ACTIVE_LOOPS.remove(loopId(mech))) {
            mech.stopLoopSound(loopKey(mech));
        }
    }

    @Override
    public void tickWeaponInAction(ActionWeapon.WeaponMechInterface mech, int tick, boolean isOnFire) {
        if (!isOnFire) {
            return;
        }

        var world = mech.getWorld();

        if (!mech.consumeEnergy(ENERGY_COST)) {
            if (world.isClientSide()) {
                stopLoop(mech);
            }
            return;
        }

        Vec3 muzzle = mech.getOffset().add(mech.getAimAdjustedMuzzleOffset(localMuzzle(mech), localMount(mech)));
        Vec3 dir = mech.getCameraTargetPosition().subtract(muzzle);
        if (dir.lengthSqr() < 4.0D) {
            // aiming at something closer than the muzzle itself: just spray straight ahead
            dir = new Vec3(0, 0, 1).yRot((float) Math.toRadians(-mech.getYRot()));
        }
        dir = dir.normalize();

        if (!world.isClientSide()) {
            burn(mech, world, muzzle, dir);
        } else {
            spray(world, muzzle, dir);
            if (ACTIVE_LOOPS.add(loopId(mech))) {
                mech.playSoundEffect(SoundEvents.FIRECHARGE_USE);
                mech.startLoopSound(loopKey(mech), PomkotsMechs.SE_BOOSTER_EVENT.get());
            }
        }
    }

    private void burn(ActionWeapon.WeaponMechInterface mech, Level world, Vec3 muzzle, Vec3 dir) {
        var mechEntity = mech.getMechEntity();
        Vec3 end = muzzle.add(dir.scale(RANGE));
        var wall = world.clip(new ClipContext(muzzle, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, mechEntity));
        double reach = wall.getType() == HitResult.Type.MISS ? RANGE : wall.getLocation().distanceTo(muzzle) + 1.0D;

        float damage = mech.applySkillDamageModifier(this.getDamage(mech.getItemStack()), this.getWeaponCategory());
        var driver = mech.getDrivingPassenger();
        DamageSource ds = driver instanceof Player p
                ? mech.damageSources().playerAttack(p)
                : mech.damageSources().generic();

        for (var ent : world.getEntities(mechEntity, new AABB(muzzle, end).inflate(RANGE * 0.3D))) {
            if (!(ent instanceof LivingEntity le) || !le.isAlive() || mech.isSelf(ent)) {
                continue;
            }
            if (Utils.isRidingPomkotsVehicle(ent)) {
                // pilots are shielded by their machine; burn the machine, not the seat
                continue;
            }

            // closest point of the target's box to the flame axis decides whether it is inside the cone
            var box = le.getBoundingBox();
            Vec3 center = box.getCenter();
            double along = Math.max(0.0D, Math.min(reach, center.subtract(muzzle).dot(dir)));
            Vec3 onAxis = muzzle.add(dir.scale(along));
            Vec3 nearest = new Vec3(
                    Math.max(box.minX, Math.min(box.maxX, onAxis.x)),
                    Math.max(box.minY, Math.min(box.maxY, onAxis.y)),
                    Math.max(box.minZ, Math.min(box.maxZ, onAxis.z)));
            Vec3 toTarget = nearest.subtract(muzzle);
            double dist = toTarget.length();
            if (dist > reach) {
                continue;
            }
            double radial = nearest.distanceTo(onAxis);
            double allowed = NEAR_RADIUS + along * Math.sqrt(1.0D - CONE_COS * CONE_COS) / CONE_COS;
            if (radial > allowed) {
                continue;
            }
            if (dist > 0.5D) {
                var block = world.clip(new ClipContext(muzzle, nearest, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mechEntity));
                if (block.getType() != HitResult.Type.MISS && block.getLocation().distanceTo(muzzle) < dist - 0.5D) {
                    continue;
                }
            }

            le.damageCooldownTime = 0; // every pulse counts, like the mod's other rapid-fire weapons
            le.hurt(ds, damage);
            if (!le.isInWaterOrRain()) {
                le.igniteForSeconds(BURN_SECONDS);
            }
        }
    }

    private void spray(Level world, Vec3 muzzle, Vec3 dir) {
        var random = world.getRandom();
        for (int i = 0; i < 9; i++) {
            double speed = 1.25D + random.nextDouble() * 0.75D;
            Vec3 v = dir.add(
                    (random.nextDouble() - 0.5D) * 0.2D,
                    (random.nextDouble() - 0.5D) * 0.2D,
                    (random.nextDouble() - 0.5D) * 0.2D).normalize().scale(speed);
            // spread the start along the jet so two-tick pulses read as one continuous stream
            Vec3 pos = muzzle.add(v.scale(random.nextDouble() * 2.0D));
            world.addAlwaysVisibleParticle(PomkotsMechs.FLAME_JET.get(), true, pos.x, pos.y, pos.z, v.x, v.y, v.z);
        }
    }

    @Override
    public PomkotsCustomThrowableProjectile.RangeCategory getCurrentRange(int distance) {
        if (distance <= RANGE * 0.7D) {
            return PomkotsCustomThrowableProjectile.RangeCategory.OPTIMAL;
        } else if (distance <= RANGE) {
            return PomkotsCustomThrowableProjectile.RangeCategory.EFFECTIVE;
        }
        return PomkotsCustomThrowableProjectile.RangeCategory.OUT;
    }

    @Override
    public WeaponAIProfile adjustAIProfile(WeaponAIProfile categoryProfile) {
        // The flame only burns while the trigger is held (a one-tick pull never reaches the first pulse), and opening
        // fire from beyond its reach would only drain the generator.
        return new WeaponAIProfile(0.0F, AI_KEEP_RANGE, AI_FIRE_RANGE, true, AI_BURST_TICKS,
                categoryProfile.minFireDelay(), categoryProfile.maxFireDelay());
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
            stopLoop(context);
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
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("Activation", 0, state -> PlayState.STOP)
                .triggerableAnim("use", RawAnimation.begin().thenPlay("animation.weapon.use"))
                .triggerableAnim("stop", RawAnimation.begin().thenPlay("animation.weapon.idle"))
        );
    }

    @Override
    public WeaponAttachPoint getWeaponAttachPoint() {
        return WeaponAttachPoint.ATTACH_POINT_ARM;
    }

    @Override
    public WeaponCategory getWeaponCategory() {
        // close-range profile for AI pilots and the short-range damage skill
        return WeaponCategory.SHOT_GUN;
    }

    @Override
    public Motion getMotion() {
        return Motion.GATLING_GUN;
    }

    @Override
    public int getCoolTime() {
        return 20;
    }

    @Override
    public String getPartsSeriesName() {
        return "toya";
    }
}
