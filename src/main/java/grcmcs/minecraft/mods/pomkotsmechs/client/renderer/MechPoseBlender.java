package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.animation.AnimationController;
import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.renderer.base.BoneSnapshots;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.Pmvc01Entity;
import net.minecraft.util.Mth;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Takes the jumps out of the mech's weapon poses. The weapon clips and the aim pitch are switched on and off from one
 * frame to the next, whatever pose the mech is in. On every such switch the difference between the pose that was on
 * screen and the new one is kept and faded out on top of the animation, which itself keeps running.
 */
final class MechPoseBlender {
    private static final String[] BONES = {
            "hips", "spine", "body", "body_rot",
            "right_shoulder", "right_upper_arm", "right_lower_arm", "right_hand", "weapon_right_hand", "weapon_right_arm",
            "left_shoulder", "left_upper_arm", "left_lower_arm", "left_hand", "weapon_left_hand", "weapon_left_arm",
            "right_shoulder_hunger_sub", "right_shoulder_hunger_rotate", "weapon_right_shoulder",
            "left_shoulder_hunger_sub", "left_shoulder_hunger_rotate", "weapon_left_shoulder",
            "right_upper_leg", "right_lower_leg", "right_foot",
            "left_upper_leg", "left_lower_leg", "left_foot"
    };
    /** The controllers that play the weapon clips, in the order of the weapon slots. */
    private static final String[] CONTROLLERS = {"right_hand", "left_hand", "right_shoulder", "left_shoulder"};
    private static final int VALUES = 6;
    /** Short enough to have the gun up when a rifle fires, two ticks after the key. */
    private static final float START_TICKS = 3.0F;
    private static final float END_TICKS = 8.0F;
    private static final float MAX_GAP_TICKS = 5.0F;

    private static final Map<Pmvc01Entity, State> STATES = new WeakHashMap<>();

    record Frame(Pmvc01Entity mech, int poseKey, int poseCount, float now) {}

    private static final class State {
        private int poseKey;
        private int poseCount;
        private int finishedClips;
        private float lastFrame;
        private float blendStart;
        private float blendTicks;
        private final float[] shown = new float[BONES.length * VALUES];
        private final float[] offset = new float[BONES.length * VALUES];
    }

    private MechPoseBlender() {}

    static Frame captureFrame(Pmvc01Entity mech, float partialTick) {
        return new Frame(mech, mech.getWeaponPoseKey(), mech.getWeaponPoseCount(), mech.tickCount + partialTick);
    }

    static void apply(Frame frame, BoneSnapshots snapshots) {
        State state = STATES.get(frame.mech());
        // the workbench preview draws the same mech with a partial tick of its own, so the time may step back a little
        boolean continues = state != null && Math.abs(frame.now() - state.lastFrame) < MAX_GAP_TICKS;
        if (state == null) {
            state = new State();
            STATES.put(frame.mech(), state);
        }

        int finishedClips = finishedClips(frame.mech());
        boolean newPose = state.poseKey != frame.poseKey();
        // some clips end before their action does, which also lets go of the mech
        boolean switched = continues && (newPose || (finishedClips & ~state.finishedClips) != 0);
        if (!continues) state.blendTicks = 0;
        if (switched) {
            state.blendStart = frame.now();
            state.blendTicks = !newPose || frame.poseCount() < state.poseCount ? END_TICKS : START_TICKS;
        }
        state.poseKey = frame.poseKey();
        state.poseCount = frame.poseCount();
        state.finishedClips = finishedClips;
        state.lastFrame = frame.now();

        float weight = 0;
        if (state.blendTicks > 0) {
            float x = Mth.clamp((frame.now() - state.blendStart) / state.blendTicks, 0, 1);
            weight = 1 - x * x * (3 - 2 * x);
            if (weight == 0) state.blendTicks = 0;
        }

        float[] pose = new float[VALUES];
        for (int b = 0; b < BONES.length; b++) {
            BoneSnapshot bone = snapshots.get(BONES[b]).orElse(null);
            if (bone == null) continue;
            read(bone, pose);
            int at = b * VALUES;
            if (switched) {
                for (int i = 0; i < VALUES; i++) {
                    float difference = state.shown[at + i] - pose[i];
                    state.offset[at + i] = i < 3 ? wrap(difference) : difference;
                }
            }
            if (weight > 0) {
                for (int i = 0; i < VALUES; i++) pose[i] += state.offset[at + i] * weight;
                bone.setRotation(pose[0], pose[1], pose[2]);
                bone.setTranslation(pose[3], pose[4], pose[5]);
            }
            System.arraycopy(pose, 0, state.shown, at, VALUES);
        }
    }

    /** One bit for each running weapon action whose clip is over. */
    private static int finishedClips(Pmvc01Entity mech) {
        Map<String, AnimationController<Pmvc01Entity>> controllers =
                mech.getAnimatableInstanceCache().<Pmvc01Entity>getManagerForId(mech.getId()).getAnimationControllers();
        int finished = 0;
        for (int i = 0; i < CONTROLLERS.length; i++) {
            AnimationController<Pmvc01Entity> controller = controllers.get(CONTROLLERS[i]);
            if (controller != null && mech.isWeaponSlotInAction(Pmvc01Entity.INV_WEAPON_RIGHT_HAND + i)
                    && controller.hasAnimationFinished()) finished |= 1 << i;
        }
        return finished;
    }

    private static void read(BoneSnapshot bone, float[] pose) {
        pose[0] = bone.getRotX();
        pose[1] = bone.getRotY();
        pose[2] = bone.getRotZ();
        pose[3] = bone.getTranslateX();
        pose[4] = bone.getTranslateY();
        pose[5] = bone.getTranslateZ();
    }

    private static float wrap(float radians) {
        return radians - Mth.TWO_PI * Math.round(radians / Mth.TWO_PI);
    }
}
