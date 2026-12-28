package grcmcs.minecraft.mods.pomkotsmechs.client.geo;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.renderer.base.BoneSnapshots;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.CachedBoneFinder;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * Turns a mech with the PMB13 torso into an aircraft while its flight unit changes mode: the frame lies down, the chest
 * plate swings up as the nose, the wings sweep back and the engines, fins and skirts line up behind them. Angles are
 * those of the animation files, in degrees; every value is absolute because a frame can be posed more than once.
 *
 * @param plane 0 standing, 1 aircraft
 * @param wings 0 folded, 1 spread; the wings also open for GERWALK mode, where the frame keeps standing
 */
public record JetFold(float plane, float wings, boolean boost) {
    private static final JetFold NONE = new JetFold(0, 0, false);
    private static final float WING_TURN = 121.6F * Mth.DEG_TO_RAD;
    /** Share of the wing's way for GERWALK mode. */
    private static final float WING_HALF_OPEN = 0.33F;
    /** Pivots of the pmvc01 model, height and depth. */
    private static final float HIPS_Y = 31.5F;
    private static final float HIPS_Z = -3F;

    public static JetFold of(@Nullable CachedBoneFinder mech) {
        return mech == null || mech.getJetWings() <= 0 ? NONE
                : new JetFold(mech.getJetPlane(), mech.getJetWings(), mech.isJetBoost());
    }

    /** The frame every part hangs on. */
    public void poseMech(BoneSnapshots bones) {
        if (plane <= 0) {
            return;
        }
        turn(bones, "hips", 82 * plane, 0, 0);
        bones.ifPresent("hips", bone -> bone.setTranslation(0, 14 * plane, 0));
        for (int side = -1; side <= 1; side += 2) {
            String name = name(side);
            turn(bones, name + "_shoulder", 0, 0, 0);
            turn(bones, name + "_upper_arm", Mth.lerp(plane, 20, 14), 0, side * Mth.lerp(plane, 75, 82));
            turn(bones, name + "_lower_arm", Mth.lerp(plane, -75, -172), 0, 0);
            turn(bones, name + "_upper_leg", -10 * plane, 0, 0);
            turn(bones, name + "_lower_leg", 24 * plane, 0, 0);
            turn(bones, name + "_foot", 58 * plane, 0, 0);
            turn(bones, "weapon_" + name + "_shoulder", -12 * plane, 0, 0);
        }
        // the pilot's cameras rise over the machine instead of swinging into the nose with the head
        raiseCamera(bones, "maincam", 79.5F, -2.25F, 35);
        raiseCamera(bones, "eyecam", 82.9F, -19.1F, 28);
    }

    /** Holds a camera bone with its pivot at height y and depth z where it is while standing, plus a lift. */
    private void raiseCamera(BoneSnapshots bones, String name, float pivotY, float pivotZ, float lift) {
        bones.ifPresent(name, bone -> {
            float angle = 82 * plane * Mth.DEG_TO_RAD;
            float y = pivotY - HIPS_Y;
            float z = pivotZ - HIPS_Z;
            float up = y - 14 * plane + lift * Math.min(1, 1.6F * plane);
            bone.setTranslation(0, up * Mth.cos(angle) - z * Mth.sin(angle) - y, up * Mth.sin(angle) + z * Mth.cos(angle) - z);
        });
    }

    /** Whatever head it wears looks along the flight path. */
    public void poseHead(BoneSnapshots bones) {
        if (plane > 0) {
            // some heads have a joint at the neck above a head_parts bone whose own pivot is elsewhere
            turn(bones, bones.get("head").isPresent() ? "head" : "head_parts", -76 * plane, 0, 0);
        }
    }

    public void poseTorso(BoneSnapshots bones) {
        float hover = wings - plane;
        if (wings > 0) {
            turn(bones, "beak", -146 * plane - 31 * hover, 0, 0);
            bones.ifPresent("beak", bone -> bone.setTranslation(0, 2 * plane, -7 * plane));
        }
        Vector3f wing = new Quaternionf().rotationAxis(WING_TURN * (plane + WING_HALF_OPEN * hover), 0.98346F, -0.00376F, -0.18108F)
                .getEulerAnglesZYX(new Vector3f());
        for (int side = -1; side <= 1; side += 2) {
            String name = name(side);
            int left = side;
            if (wings > 0) {
                bones.ifPresent(name + "_wing", bone -> {
                    bone.setRotX(wing.x);
                    bone.setRotY(-left * wing.y);
                    bone.setRotZ(-left * wing.z);
                });
                turn(bones, name + "_nacelle", -10 * plane + 35 * hover, 0, side * 3 * plane);
                turn(bones, name + "_fin", -12 * wings, 0, side * -10 * wings);
            }
            bones.ifPresent(name + "_flame", bone -> flame(bone, left));
        }
    }

    /** Exhaust of the engines: long in flight, short while hovering, flickering. */
    private void flame(BoneSnapshot bone, int side) {
        float power = Math.max(plane, 0.55F * wings);
        Bones.setHidden(bone, power < 0.3F);
        double time = (Util.getMillis() % 1_000_000L) / 1000.0;
        float flicker = (float) (Math.sin(time * 71 + side) * 0.12 + Math.sin(time * 113 + side * 2) * 0.08);
        float width = 0.85F + 0.15F * power + flicker * 0.4F;
        bone.setScale(width, power * (boost ? 2F : 1F) * (1 + flicker), width);
    }

    public void poseArms(BoneSnapshots bones) {
        for (int side = -1; side <= 1 && plane > 0; side += 2) {
            turn(bones, name(side) + "_plate", -20 * plane, 0, side * -14 * plane);
        }
    }

    public void poseLegs(BoneSnapshots bones) {
        if (wings <= 0) {
            return;
        }
        turn(bones, "tail", -14 * plane, 0, 0);
        for (int side = -1; side <= 1; side += 2) {
            turn(bones, name(side) + "_binder", -38 * plane, 0, side * -24 * wings);
            turn(bones, name(side) + "_knee_fin", -18 * plane, 0, 0);
        }
    }

    private static String name(int side) {
        return side > 0 ? "left" : "right";
    }

    /** GeckoLib turns the x and y angles of the files around when it bakes them. */
    private static void turn(BoneSnapshots bones, String name, float x, float y, float z) {
        bones.ifPresent(name, bone -> {
            bone.setRotX(-x * Mth.DEG_TO_RAD);
            bone.setRotY(-y * Mth.DEG_TO_RAD);
            bone.setRotZ(z * Mth.DEG_TO_RAD);
        });
    }
}
