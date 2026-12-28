package grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.custom.BulletBeamEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.custom.BulletMachineEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.custom.BulletRifleEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.custom.GiantTomahawkEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.custom.MissileGenericLargeEntity;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.BasePartsItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.DodoItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.KintokiItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.KutaraItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.MashuItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.Pmb10SniperItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.Pmb12mk2TentacleItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.ToyaItem;
import grcmcs.minecraft.mods.pomkotsmechs.util.Utils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What a mech weapon does in the hands of a walking boss. The weapons' own firing code is tied to a piloted mech, so
 * the boss fires the same projectiles on its own schedule, with damage taken from the boss instead of the item level.
 */
final class BossArmament {
    static final int RIGHT_HAND = 0;
    static final int LEFT_HAND = 1;
    static final int RIGHT_SHOULDER = 2;
    static final int LEFT_SHOULDER = 3;
    static final int SLOTS = 4;

    /** Length of the aiming animations; shots fall between ticks 12 and 40. */
    static final int FIRE_TICKS = 48;
    private static final double FLAME_RANGE = 22;

    enum Kind {
        RIFLE(-1), SNIPER(-1), BEAM(-1), GATLING(70), SHOTGUN(35), FLAME(20), GRENADE(-1), MISSILES(-1), HEAVY_MISSILE(-1),
        LASER(-1), TOMAHAWK(60), MELEE(22);

        /** Greatest distance at which the boss uses it, -1 for any. */
        final int range;

        Kind(int range) {
            this.range = range;
        }

        boolean reaches(double distance) {
            return range < 0 || distance <= range;
        }
    }

    private BossArmament() {
    }

    static boolean isShoulderWeapon(ItemStack stack) {
        return stack.getItem() instanceof BasePartsItem.Weapon weapon
                && weapon.getWeaponAttachPoint() == BasePartsItem.WeaponInterface.WeaponAttachPoint.ATTACH_POINT_SHOULDER;
    }

    static @Nullable Kind kindOf(ItemStack stack) {
        if (!(stack.getItem() instanceof BasePartsItem.Weapon weapon)) {
            return null;
        }
        if (weapon instanceof MashuItem) {
            return Kind.BEAM;
        } else if (weapon instanceof KutaraItem || weapon instanceof Pmb12mk2TentacleItem) {
            return Kind.LASER;
        } else if (weapon instanceof DodoItem) {
            return Kind.HEAVY_MISSILE;
        } else if (weapon instanceof ToyaItem) {
            return Kind.FLAME;
        } else if (weapon instanceof KintokiItem) {
            return Kind.TOMAHAWK;
        } else if (weapon instanceof Pmb10SniperItem) {
            return Kind.SNIPER;
        }
        return switch (weapon.getWeaponCategory()) {
            case RIFLE -> Kind.RIFLE;
            case MACHINE_GUN -> Kind.GATLING;
            case SHOT_GUN -> Kind.SHOTGUN;
            case GRENADE -> Kind.GRENADE;
            case MISSILE -> Kind.MISSILES;
            default -> Kind.MELEE;
        };
    }

    static void fire(HumanoidBossEntity boss, int slot, Kind kind, int tick, LivingEntity target) {
        double side = slot % 2 == 0 ? -1 : 1;
        Vec3 muzzle = slot < RIGHT_SHOULDER
                ? new Vec3(side * 2.3, boss.armHeight(), 7)
                : new Vec3(side * 1.9, boss.armHeight() + 2.6, 4.5);
        float bullet = boss.getMechData().bulletDamage;
        float grenade = boss.getMechData().grenadeDamage;
        ServerLevel level = (ServerLevel) boss.level();

        switch (kind) {
            case RIFLE -> {
                if (every(tick, 12, 36, 4)) {
                    shoot(boss, target, new BulletRifleEntity(PomkotsMechs.BULLET_RIFLE.get(), level, boss, bullet * 0.7F), muzzle, 5, 1);
                    sound(boss, PomkotsMechs.SE_RIFLE.get(), 1);
                }
            }
            case SNIPER -> {
                if (tick == 18 || tick == 36) {
                    shoot(boss, target, new BulletRifleEntity(PomkotsMechs.BULLET_RIFLE.get(), level, boss, bullet * 2.5F), muzzle, 7, 0);
                    sound(boss, PomkotsMechs.SE_GRENADE_EVENT.get(), 1.3F);
                }
            }
            case BEAM -> {
                if (every(tick, 14, 34, 10)) {
                    shoot(boss, target, new BulletBeamEntity(PomkotsMechs.BULLET_BEAM.get(), level, boss, bullet * 1.3F), muzzle, 5, 0);
                    sound(boss, PomkotsMechs.SE_BEAM1.get(), 1);
                }
            }
            case GATLING -> {
                if (every(tick, 12, 40, 2)) {
                    shoot(boss, target, new BulletMachineEntity(PomkotsMechs.BULLET_MACHINE_LARGE.get(), level, boss, bullet * 0.3F), muzzle, 5, 3);
                }
                if (every(tick, 12, 40, 4)) {
                    sound(boss, PomkotsMechs.SE_GATLING_EVENT.get(), 0.7F);
                }
            }
            case SHOTGUN -> {
                if (every(tick, 14, 32, 18)) {
                    for (int i = 0; i < 10; i++) {
                        shoot(boss, target, new BulletMachineEntity(PomkotsMechs.BULLET_MACHINE.get(), level, boss, bullet * 0.35F), muzzle, 4, 11);
                    }
                    sound(boss, PomkotsMechs.SE_SHOTGUN.get(), 0.8F);
                }
            }
            case FLAME -> {
                if (every(tick, 12, 40, 2)) {
                    flame(boss, level, target, boss.local(muzzle.x, muzzle.y, muzzle.z), bullet * 0.25F);
                }
            }
            case GRENADE -> {
                if (every(tick, 14, 34, 10)) {
                    boss.grenade(target, muzzle, grenade * 0.7F, 4, 0.5F);
                    sound(boss, PomkotsMechs.SE_GRENADE_EVENT.get(), 1);
                }
            }
            case MISSILES -> {
                if (every(tick, 14, 29, 3)) {
                    int volley = (tick - 14) / 3;
                    boss.missile(target, muzzle, -15F - volley * 8, (float) -side * (15 + volley * 9), 4F);
                    sound(boss, PomkotsMechs.SE_MISSILE_EVENT.get(), 1);
                }
            }
            case HEAVY_MISSILE -> {
                if (tick == 20) {
                    shoot(boss, target, new MissileGenericLargeEntity(PomkotsMechs.MISSILE_GENERIC_LARGE.get(), level, boss,
                            target, grenade * 1.6F, 1.6F), muzzle, 1.6F, 0);
                    sound(boss, PomkotsMechs.SE_MISSILE_EVENT.get(), 0.6F);
                }
            }
            case LASER -> {
                if (tick == 16 || tick == 32) {
                    boss.laserPulse(target, muzzle, 1F, grenade * 0.8F, 3);
                    sound(boss, PomkotsMechs.SE_BEAM2.get(), 1);
                }
            }
            case TOMAHAWK -> {
                if (tick == 18) {
                    shoot(boss, target, new GiantTomahawkEntity(PomkotsMechs.GIANT_TOMAHAWK.get(), level, boss,
                            boss.getMechData().meleeDamage), muzzle, 2.5F, 0);
                    sound(boss, PomkotsMechs.SE_THROW.get(), 0.7F);
                }
            }
            case MELEE -> {
            }
        }
    }

    private static boolean every(int tick, int from, int to, int step) {
        return tick >= from && tick <= to && (tick - from) % step == 0;
    }

    static void sound(HumanoidBossEntity boss, SoundEvent sound, float pitch) {
        boss.level().playSound(null, boss.getX(), boss.getY() + 8, boss.getZ(), sound, SoundSource.HOSTILE, 3F, pitch);
    }

    static void shoot(HumanoidBossEntity boss, LivingEntity target, ThrowableProjectile shot, Vec3 muzzle,
                              float speed, float spread) {
        Vec3 from = boss.muzzleFor(target, muzzle);
        shot.setPos(boss.local(from.x, from.y, from.z));
        float[] angle = Utils.getShootingAngle(shot, target, true);
        shot.shootFromRotation(shot, angle[0], angle[1], boss.getFallFlyingTicks(), speed, spread);
        boss.level().addFreshEntity(shot);
        boss.muzzleFlash(muzzle, 20D);
    }

    /** One pulse of the flamethrower: burns everything inside a cone that no wall covers. */
    private static void flame(HumanoidBossEntity boss, ServerLevel level, LivingEntity target, Vec3 muzzle, float damage) {
        Vec3 direction = target.getBoundingBox().getCenter().subtract(muzzle).normalize();
        var random = boss.getRandom();
        for (int i = 0; i < 9; i++) {
            Vec3 v = direction.offsetRandom(random, 0.25F).normalize().scale(1.3 + random.nextDouble() * 0.8);
            level.sendParticles(PomkotsMechs.FLAME_JET.get(), true, true, muzzle.x, muzzle.y, muzzle.z, 0, v.x, v.y, v.z, 1);
        }
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(muzzle, muzzle.add(direction.scale(FLAME_RANGE))).inflate(6), boss::isStrikeTarget)) {
            Vec3 centre = victim.getBoundingBox().getCenter();
            Vec3 to = centre.subtract(muzzle);
            double along = to.dot(direction);
            double aside = to.subtract(direction.scale(along)).length() - victim.getBbWidth() * 0.5;
            if (along < 0 || along > FLAME_RANGE || aside > 1.5 + along * 0.2) {
                continue;
            }
            if (level.clip(new ClipContext(muzzle, centre, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, boss))
                    .getType() != HitResult.Type.MISS) {
                continue;
            }
            victim.damageCooldownTime = 0;
            victim.hurt(boss.damageSources().mobAttack(boss), damage);
            if (!victim.isInWaterOrRain()) {
                victim.igniteForSeconds(3);
            }
        }
    }
}
