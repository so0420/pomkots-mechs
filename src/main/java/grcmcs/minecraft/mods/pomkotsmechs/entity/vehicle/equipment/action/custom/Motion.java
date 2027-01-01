package grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.equipment.action.custom;

import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;

public abstract class Motion {
    /** Post-release action lengths used by the three-stage laser motion. */
    public static int CHARGE_LASER_PULSE_POST_RELEASE_TICKS = 16;
    public static int CHARGE_LASER_SUSTAIN_POST_RELEASE_TICKS = 91;

    /** Ticks SPIN_UP_GATLING_GUN spins before its first shot. */
    public static final int SPIN_UP_TICKS = 30;

    protected int maxActionTick;
    protected int interval;
    protected Set<Integer> actualFireTick;

    public int getMaxActionTick() {
        return maxActionTick;
    }

    public int getInterval() {
        return interval;
    }

    public Set<Integer> getActualFireTick() {
        return actualFireTick;
    }

    public abstract MotionType getType();

    public abstract String getAnimationName(ActionWeapon act, String side);

    public abstract boolean concurrentAvailable();

    /** CONTINUOUS motions: whether a shot goes out this many ticks after the first one. */
    public boolean isContinuousFireTick(int ticksSinceFirstShot) {
        return ticksSinceFirstShot % interval == 0;
    }

    /** CHARGE motions: ticks between releasing the key and the shot. */
    public int getChargeFireDelay() {
        return 5;
    }

    /** CHARGE motions: a release earlier than this many ticks is held back until the ready pose is reached. */
    public int getMinChargeTick() {
        return 0;
    }

    /** CHARGE motions: true to restart the cooldown at the release instead of counting it from the press. */
    public boolean restartsCoolTimeOnFire() {
        return false;
    }

    /** Ticks the mech keeps pointing a hand gun after the shot. The clip of such a motion has to end in the aiming pose. */
    public int getAimHoldTicks() {
        return 0;
    }

    public enum MotionType {
        ONE_SHOT,
        CONTINUOUS,
        MULTI_LOCK,
        CHARGE,
        TOGGLE
    };

    public static Motion RIFLE = new Motion() {
        public Motion init() {
            maxActionTick = 10;
            interval = -1;
            actualFireTick = new HashSet<>();
            actualFireTick.add(2);

            return this;
        }

        @Override
        public MotionType getType() {
            return MotionType.ONE_SHOT;
        }

        @Override
        public String getAnimationName(ActionWeapon act, String side) {
            return "animation.pmv01.w_rifle_" + side;
        }

        @Override
        public boolean concurrentAvailable() {
            return true;
        }

        @Override
        public int getAimHoldTicks() {
            return 12;
        }
    }.init();

    public static Motion GATLING_GUN = new Motion() {
        public Motion init() {
            maxActionTick = 9;
            interval = 2;
            actualFireTick = new HashSet<>();
            actualFireTick.add(4);

            return this;
        }

        @Override
        public MotionType getType() {
            return MotionType.CONTINUOUS;
        }

        @Override
        public String getAnimationName(ActionWeapon act, String side) {
            if (!act.isInFire()) {
                return "animation.pmv01.w_gatring1_" + side;
            } else {
                return "animation.pmv01.w_gatring2_" + side;
            }
        }

        @Override
        public boolean concurrentAvailable() {
            return true;
        }
    }.init();

    /**
     * Gatling gun that has to spin up (Kasumi): nothing is fired for the first 1.5 seconds the key is held, then three
     * shots every four ticks (15 per second, 1.5 times GATLING_GUN).
     */
    public static Motion SPIN_UP_GATLING_GUN = new Motion() {
        public Motion init() {
            maxActionTick = 35;
            interval = 1;
            actualFireTick = new HashSet<>();
            actualFireTick.add(SPIN_UP_TICKS);

            return this;
        }

        @Override
        public MotionType getType() {
            return MotionType.CONTINUOUS;
        }

        @Override
        public boolean isContinuousFireTick(int ticksSinceFirstShot) {
            return ticksSinceFirstShot % 4 != 3;
        }

        @Override
        public String getAnimationName(ActionWeapon act, String side) {
            return GATLING_GUN.getAnimationName(act, side);
        }

        @Override
        public boolean concurrentAvailable() {
            return true;
        }
    }.init();

    public static Motion SUB_MACHINE_GUN = new Motion() {
        public Motion init() {
            maxActionTick = 9;
            interval = 2;
            actualFireTick = new HashSet<>();
            actualFireTick.add(4);

            return this;
        }

        @Override
        public MotionType getType() {
            return MotionType.CONTINUOUS;
        }

        @Override
        public String getAnimationName(ActionWeapon act, String side) {
            if (!act.isInFire()) {
                return "animation.pmv01.w_gatring1_" + side;
            } else {
                return "animation.pmv01.w_gatring2_" + side;
            }
        }

        @Override
        public boolean concurrentAvailable() {
            return true;
        }
    }.init();

    public static Motion SHOULDER_MACHINE_GUN = new Motion() {
        public Motion init() {
            maxActionTick = 9;
            interval = 2;
            actualFireTick = new HashSet<>();
            actualFireTick.add(4);

            return this;
        }

        @Override
        public MotionType getType() {
            return MotionType.CONTINUOUS;
        }

        @Override
        public String getAnimationName(ActionWeapon act, String side) {
            if (!act.isInFire()) {
                return "animation.pmv01.idle";
            } else {
                return "animation.pmv01.idle";
            }
        }

        @Override
        public boolean concurrentAvailable() {
            return true;
        }
    }.init();

    public static Motion HAND_MISSILE = new Motion() {
        public Motion init() {
            maxActionTick = 10;
            interval = -1;
            actualFireTick = new HashSet<>();
            actualFireTick.add(2);

            return this;
        }

        @Override
        public MotionType getType() {
            return MotionType.MULTI_LOCK;
        }

        @Override
        public String getAnimationName(ActionWeapon act, String side) {
            return "animation.pmv01.w_rifle_" + side;
        }

        @Override
        public boolean concurrentAvailable() {
            return true;
        }

        @Override
        public int getAimHoldTicks() {
            return 12;
        }
    }.init();

    public static Motion PUNCH = new Motion() {
        public Motion init() {
            maxActionTick = 19;
            interval = -1;
            actualFireTick = new HashSet<>();
            actualFireTick.add(10);

            return this;
        }

        @Override
        public MotionType getType() {
            return MotionType.ONE_SHOT;
        }

        @Override
        public String getAnimationName(ActionWeapon act, String side) {
            return "animation.pmv01.w_punch_" + side;
        }

        @Override
        public boolean concurrentAvailable() {
            return false;
        }
    }.init();

    /** Pile bunker: the arm stays drawn back while the key is held and strikes on release. */
    public static Motion PILE_BUNKER = new Motion() {
        public Motion init() {
            maxActionTick = 19;
            interval = -1;
            actualFireTick = new HashSet<>();
            actualFireTick.add(Integer.MAX_VALUE - maxActionTick - 1);

            return this;
        }

        @Override
        public MotionType getType() {
            return MotionType.CHARGE;
        }

        @Override
        public String getAnimationName(ActionWeapon act, String side) {
            if (act.isCharging()) {
                return "animation.pmv01.w_pile_ready_" + side;
            } else {
                return "animation.pmv01.w_pile_fire_" + side;
            }
        }

        @Override
        public boolean concurrentAvailable() {
            return false;
        }

        @Override
        public int getMinChargeTick() {
            // the wind-up takes five ticks, so a tap still hits on tick ten like the old one-shot punch
            return 5;
        }

        @Override
        public boolean restartsCoolTimeOnFire() {
            return true;
        }
    }.init();

    public static Motion TOMAHAWK = new Motion() {
        public Motion init() {
            maxActionTick = 24;
            interval = -1;
            actualFireTick = new HashSet<>();
            actualFireTick.add(10);

            return this;
        }

        @Override
        public MotionType getType() {
            return MotionType.ONE_SHOT;
        }

        @Override
        public String getAnimationName(ActionWeapon act, String side) {
            return "animation.pmv01.w_tomahawk_" + side;
        }

        @Override
        public boolean concurrentAvailable() {
            return true;
        }
    }.init();

    public static Motion SABER = new Motion() {
        public Motion init() {
            maxActionTick = 19;
            interval = -1;
            actualFireTick = new HashSet<>();
            actualFireTick.add(10);

            return this;
        }

        @Override
        public MotionType getType() {
            return MotionType.ONE_SHOT;
        }

        @Override
        public String getAnimationName(ActionWeapon act, String side) {
            return "animation.pmv01.w_saber_" + side;
        }

        @Override
        public boolean concurrentAvailable() {
            return false;
        }
    }.init();

    public static Motion CIRCLE_BLADE = new Motion() {
        public Motion init() {
            maxActionTick = 19;
            interval = -1;
            actualFireTick = new HashSet<>();
            actualFireTick.add(7);

            return this;
        }

        @Override
        public MotionType getType() {
            return MotionType.ONE_SHOT;
        }

        @Override
        public String getAnimationName(ActionWeapon act, String side) {
            return "animation.pmv01.w_circle_blade_" + side;
        }

        @Override
        public boolean concurrentAvailable() {
            return false;
        }
    }.init();

    public static Motion SHOULDER_BLADE = new Motion() {
        public Motion init() {
            maxActionTick = 19;
            interval = -1;
            actualFireTick = new HashSet<>();
            actualFireTick.add(7);

            return this;
        }

        @Override
        public MotionType getType() {
            return MotionType.ONE_SHOT;
        }

        @Override
        public String getAnimationName(ActionWeapon act, String side) {
            return "animation.pmv01.w_blade_shoulder_" + side;
        }

        @Override
        public boolean concurrentAvailable() {
            return true;
        }
    }.init();

    public static Motion YARI = new Motion() {
        public Motion init() {
            maxActionTick = 19;
            interval = -1;
            actualFireTick = new HashSet<>();
            actualFireTick.add(10);

            return this;
        }

        @Override
        public MotionType getType() {
            return MotionType.ONE_SHOT;
        }

        @Override
        public String getAnimationName(ActionWeapon act, String side) {
            return "animation.pmv01.w_yari_" + side;
        }

        @Override
        public boolean concurrentAvailable() {
            return false;
        }
    }.init();

    public static Motion DRILL = new Motion() {
        public Motion init() {
            maxActionTick = 20;
            interval = 10;
            actualFireTick = new HashSet<>();
            actualFireTick.add(10);

            return this;
        }

        @Override
        public MotionType getType() {
            return MotionType.CONTINUOUS;
        }

        @Override
        public String getAnimationName(ActionWeapon act, String side) {
            if (!act.isInFire()) {
                return "animation.pmv01.w_drill1_" + side;
            } else {
                return "animation.pmv01.w_drill2_" + side;
            }
        }

        @Override
        public boolean concurrentAvailable() {
            return false;
        }
    }.init();

    public static Motion CHARGE_HUMMER = new Motion() {
        public Motion init() {
            maxActionTick = 19;
            interval = -1;
            actualFireTick = new HashSet<>();
            actualFireTick.add(Integer.MAX_VALUE - maxActionTick - 1);

            return this;
        }

        @Override
        public MotionType getType() {
            return MotionType.CHARGE;
        }

        @Override
        public String getAnimationName(ActionWeapon act, String side) {
            if (!act.isInFire()) {
                return "animation.pmv01.w_hummer1_" + side;
            } else {
                return "animation.pmv01.w_hummer2_" + side;
            }
        }

        @Override
        public boolean concurrentAvailable() {
            return true;
        }
    }.init();

    public static Motion CHARGE_LASER = new Motion() {
        public Motion init() {
            // The fire input release fixes fireStartTick. Keep the rifle pose
            // long enough for a 40-tick sustained beam to finish naturally.
              maxActionTick = CHARGE_LASER_SUSTAIN_POST_RELEASE_TICKS;
            interval = -1;
            actualFireTick = new HashSet<>();
            actualFireTick.add(Integer.MAX_VALUE - maxActionTick - 1);
            return this;
        }

        @Override public MotionType getType() { return MotionType.CHARGE; }

        @Override
        public String getAnimationName(ActionWeapon act, String side) {
            if (act.isCharging()) {
                return "animation.pmv01.nop";
            }
            if (act.getFireStartTick() >= 40) {
                if (act.getCurrentActionTick() <= act.getFireStartTick() + 10) {
                    return "animation.pmv01.w_laser_sustain_start_" + side;
                }
                return "animation.pmv01.w_laser_sustain_" + side;
            }
            return "animation.pmv01.w_rifle_" + side;
        }

        @Override public boolean concurrentAvailable() { return true; }
    }.init();

    private static class MultiMissile extends Motion {
        private final @Nullable String fixedAnimation;

        MultiMissile(@Nullable String fixedAnimation) {
            this.fixedAnimation = fixedAnimation;
            maxActionTick = 14;
            interval = -1;
            actualFireTick = new HashSet<>();
            actualFireTick.add(2);
            actualFireTick.add(4);
            actualFireTick.add(6);
            actualFireTick.add(8);
            actualFireTick.add(10);
            actualFireTick.add(12);
        }

        @Override
        public MotionType getType() {
            return MotionType.MULTI_LOCK;
        }

        @Override
        public String getAnimationName(ActionWeapon act, String side) {
            return fixedAnimation != null ? fixedAnimation : "animation.pmv01.w_missile_" + side;
        }

        @Override
        public boolean concurrentAvailable() {
            return true;
        }
    }

    public static Motion MULTI_MISSILE = new MultiMissile(null);

    /**
     * Shoulder grenade cannon (Biwa): holding the key shoulders the cannon and keeps it ready, releasing fires.
     * maxActionTick is the length of the recoil animation played after the release.
     */
    private static class ShoulderCannon extends Motion {
        private final String animation;

        ShoulderCannon(String animation) {
            this.animation = animation;
            maxActionTick = 13;
            interval = -1;
            actualFireTick = new HashSet<>();
            actualFireTick.add(Integer.MAX_VALUE - maxActionTick - 1);
        }

        @Override
        public MotionType getType() {
            return MotionType.CHARGE;
        }

        @Override
        public String getAnimationName(ActionWeapon act, String side) {
            if (act.isCharging()) {
                return "animation.pmv01." + animation + "_ready_" + side;
            }
            return "animation.pmv01." + animation + "_fire_" + side;
        }

        @Override
        public int getChargeFireDelay() {
            return 2;
        }

        @Override
        public int getMinChargeTick() {
            return 3;
        }

        @Override
        public boolean restartsCoolTimeOnFire() {
            return true;
        }

        @Override
        public boolean concurrentAvailable() {
            return true;
        }
    }

    /** The cannon hangs down the back and swings over the shoulder. */
    public static Motion GRENADE = new ShoulderCannon("w_grenade");

    /** The cannon stands upright behind the shoulder and tips forward. */
    public static Motion UPRIGHT_GRENADE = new ShoulderCannon("w_upright_grenade");

    /** MULTI_MISSILE for launchers that already face forward, so the shoulder mount stays still. */
    public static Motion FIXED_MULTI_MISSILE = new MultiMissile("animation.pmv01.nop");

    public static Motion LARGE_MISSILE = new Motion() {
        public Motion init() {
            maxActionTick = 14;
            interval = -1;
            actualFireTick = new HashSet<>();
            actualFireTick.add(4);

            return this;
        }

        @Override
        public MotionType getType() {
            return MotionType.MULTI_LOCK;
        }

        @Override
        public String getAnimationName(ActionWeapon act, String side) {
            return "animation.pmv01.w_largemissile";
        }

        @Override
        public boolean concurrentAvailable() {
            return false;
        }
    }.init();

    public static Motion GRENADE_HAND = new Motion() {
        public Motion init() {
            maxActionTick = 14;
            interval = -1;
            actualFireTick = new HashSet<>();
            actualFireTick.add(4);

            return this;
        }

        @Override
        public MotionType getType() {
            return MotionType.ONE_SHOT;
        }

        @Override
        public String getAnimationName(ActionWeapon act, String side) {
            return "animation.pmv01.w_baz_" + side;
        }

        @Override
        public boolean concurrentAvailable() {
            return true;
        }

        @Override
        public int getAimHoldTicks() {
            return 12;
        }
    }.init();

    public static Motion ROAD_ROLLER = new Motion() {
        public Motion init() {
            maxActionTick = 21;
            interval = 10;
            actualFireTick = new HashSet<>();
            actualFireTick.add(20);

            return this;
        }

        @Override
        public MotionType getType() {
            return MotionType.CONTINUOUS;
        }

        @Override
        public String getAnimationName(ActionWeapon act, String side) {
            if (!act.isInFire()) {
                return "animation.pmv01.w_roller1_" + side;
            } else {
                return "animation.pmv01.w_roller2_" + side;
            }
        }

        @Override
        public boolean concurrentAvailable() {
            return false;
        }
    }.init();

    public static Motion RAISE_THROW = new Motion() {
        public Motion init() {
            maxActionTick = 9;
            interval = -1;
            actualFireTick = new HashSet<>();
            actualFireTick.add(4);

            return this;
        }

        @Override
        public MotionType getType() {
            return MotionType.TOGGLE;
        }

        @Override
        public String getAnimationName(ActionWeapon act, String side) {
            var mech = act.getOwner();
            if (mech != null) {
                if (act.isInAction()) {
                    if (act.isToggleOnStart()) {
                        return "animation.pmv01.w_throw_1";
                    } else {
                        return "animation.pmv01.w_throw_3";
                    }
                } else {
                    if (act.isToggleOn()) {
                        return "animation.pmv01.w_throw_2";
                    } else {
                        return "animation.pmv01.idle";
                    }
                }
            } else {
                return "animation.pmv01.idle";
            }
        }

        @Override
        public boolean concurrentAvailable() {
            return false;
        }
    }.init();
}
