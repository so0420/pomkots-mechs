package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.util.RenderUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.Pmvc01Entity;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.BasePartsItem.WeaponInterface.MeleeTrail;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Client-only sheets of light swept by the edge of a melee weapon during its blow. Drawn for every mech in view: blue for
 * the one the player pilots, red for all others, so both sides of a fight can read the reach of the swing.
 */
final class MeleeTrailRenderer {
    private static final double MAX_VIEW_DISTANCE_SQR = 180.0D * 180.0D;
    private static final double MAX_STEP_SQR = 20.0D * 20.0D;
    private static final float LIFETIME_TICKS = 8.0F;
    private static final int MAX_SAMPLES = 64;
    /** Closer samples are merged, so that the samples always last for the whole lifetime. */
    private static final float MIN_SAMPLE_TICKS = 0.15F;
    /** Sheets between two frames, so that a fast swing stays round at a low frame rate. */
    private static final int SUBDIVISIONS = 4;
    private static final int SLOTS = 4;
    private static final int OWN = 0x38B6FF;
    private static final int OTHER = 0xFF4A26;
    private static final Map<Pmvc01Entity, State> TRAILS = new WeakHashMap<>();

    /** The trail is part of the mech's rendering, but may reach far out of its box. */
    static boolean hasTrail(Pmvc01Entity mech) {
        return TRAILS.containsKey(mech);
    }

    record Frame(Pmvc01Entity mech, boolean removed, Vec3 origin, float now, boolean visible, boolean own) {}

    private record Sample(Vec3 base, Vec3 tip, float time, boolean first) {}

    private static final class State {
        private final List<Deque<Sample>> trails = new ArrayList<>();
        private final float[] lastCapture = new float[SLOTS];

        private State() {
            for (int i = 0; i < SLOTS; i++) trails.add(new ArrayDeque<>());
        }
    }

    static final DataTicket<Frame> FRAME = DataTicket.create("pomkotsmechs_melee_trail", Frame.class);

    private MeleeTrailRenderer() {}

    static Frame captureFrame(Pmvc01Entity mech, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        Vec3 origin = new Vec3(
                Mth.lerp(partialTick, mech.xo, mech.getX()),
                Mth.lerp(partialTick, mech.yo, mech.getY()),
                Mth.lerp(partialTick, mech.zo, mech.getZ()));
        return new Frame(mech, mech.isRemoved(), origin, mech.tickCount + partialTick,
                mech.distanceToSqr(minecraft.gameRenderer.mainCamera().position()) < MAX_VIEW_DISTANCE_SQR,
                minecraft.player != null && mech.getDrivingPassenger() == minecraft.player);
    }

    /** Call with the pose stack where the weapon's model is drawn, during the same render pass as {@link #render}. */
    static void capture(Frame frame, int weaponSlot, MeleeTrail shape, RenderPassInfo<?> renderPassInfo, PoseStack poseStack) {
        if (!frame.visible()) return;
        int slot = weaponSlot - Pmvc01Entity.INV_WEAPON_RIGHT_HAND;
        GeoBone root = renderPassInfo.model().getBone("root").orElse(null);
        if (root == null) return;

        PoseStack rootPose = new PoseStack();
        rootPose.last().set(renderPassInfo.getModelRenderMatrixPose());
        RenderUtil.transformToBone(rootPose, root);
        Vec3 offset = frame.origin().subtract(position(renderPassInfo, rootPose, Vec3.ZERO));
        Vec3 base = position(renderPassInfo, poseStack, shape.base()).add(offset);
        Vec3 tip = position(renderPassInfo, poseStack, shape.tip()).add(offset);

        State state = TRAILS.computeIfAbsent(frame.mech(), mech -> new State());
        Deque<Sample> samples = state.trails.get(slot);
        Sample last = samples.peekLast();
        boolean first = last == null || frame.now() - state.lastCapture[slot] > 3 || tip.distanceToSqr(last.tip) > MAX_STEP_SQR;
        if (last != null && frame.now() < last.time) samples.clear();
        else if (last != null && frame.now() - last.time < 0.005F) {
            // a shadow pass may have come first
            first = last.first;
            samples.removeLast();
        } else if (!first && !last.first && samples.size() > 1) {
            samples.removeLast();
            Sample previous = samples.peekLast();
            if (last.time - previous.time >= MIN_SAMPLE_TICKS) samples.addLast(last);
        }
        samples.addLast(new Sample(base, tip, frame.now(), first));
        state.lastCapture[slot] = frame.now();
        while (samples.size() > MAX_SAMPLES) samples.removeFirst();
    }

    private static Vec3 position(RenderPassInfo<?> renderPassInfo, PoseStack poseStack, Vec3 pixels) {
        Matrix4f pose = new Matrix4f(poseStack.last().pose())
                .translate((float) pixels.x / 16, (float) pixels.y / 16, (float) pixels.z / 16);
        return RenderUtil.renderPoseToPosition(
                RenderUtil.extractPoseFromRoot(pose, renderPassInfo.getPreRenderMatrixState()), 1, 1, 1);
    }

    static void render(PoseStack poseStack, Frame frame, SubmitNodeCollector collector) {
        State state = TRAILS.get(frame.mech());
        if (state == null) return;
        if (frame.removed() || !frame.visible()) {
            TRAILS.remove(frame.mech());
            return;
        }

        boolean empty = true;
        for (Deque<Sample> trail : state.trails) {
            while (!trail.isEmpty() && frame.now() - trail.peekFirst().time > LIFETIME_TICKS) trail.removeFirst();
            empty &= trail.isEmpty();
            if (trail.size() < 2) continue;
            Sample[] samples = trail.toArray(new Sample[0]);
            collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, vertices) -> sheet(vertices, pose, samples, frame, 0.8F));
        }
        if (empty) TRAILS.remove(frame.mech());
    }

    private static void sheet(VertexConsumer vertices, PoseStack.Pose pose, Sample[] samples, Frame frame, float alpha) {
        int color = frame.own() ? OWN : OTHER;
        for (int i = 1; i < samples.length; i++) {
            if (samples[i].first) continue;
            Sample before = i > 1 && !samples[i - 1].first ? samples[i - 2] : samples[i - 1];
            Sample after = i + 1 < samples.length && !samples[i + 1].first ? samples[i + 1] : samples[i];
            Sample from = samples[i - 1];
            for (int step = 1; step <= SUBDIVISIONS; step++) {
                Sample to = between(before, samples[i - 1], samples[i], after, (float) step / SUBDIVISIONS);
                strip(vertices, pose, from, to, frame, color, alpha);
                from = to;
            }
        }
    }

    private static void strip(VertexConsumer vertices, PoseStack.Pose pose, Sample from, Sample to, Frame frame, int color, float alpha) {
        // a resting weapon leaves nothing; the sheet grows solid with the speed of the tip
        double speed = from.tip.distanceTo(to.tip) / Math.max(0.01F, to.time - from.time);
        float strength = alpha * (float) Mth.clamp((speed - 0.15D) / 0.6D, 0, 1);
        if (strength <= 0) return;
        float fromFade = strength * fade(from, frame);
        float toFade = strength * fade(to, frame);

        Vec3 fromEdge = from.base.lerp(from.tip, 0.86D);
        Vec3 toEdge = to.base.lerp(to.tip, 0.86D);
        quad(vertices, pose, frame.origin(), from.base, fromEdge, toEdge, to.base, color, 0.1F * fromFade, fromFade, toFade, 0.1F * toFade);
        int edge = 0xFFFFFF & (color | 0xB0B0B0);
        quad(vertices, pose, frame.origin(), fromEdge, from.tip, to.tip, toEdge, edge, fromFade, 1.6F * fromFade, 1.6F * toFade, toFade);
    }

    private static float fade(Sample sample, Frame frame) {
        float left = Mth.clamp(1 - (frame.now() - sample.time) / LIFETIME_TICKS, 0, 1);
        return left * (2 - left);
    }

    private static Sample between(Sample a, Sample b, Sample c, Sample d, float t) {
        return new Sample(spline(a.base, b.base, c.base, d.base, t), spline(a.tip, b.tip, c.tip, d.tip, t),
                Mth.lerp(t, b.time, c.time), false);
    }

    private static Vec3 spline(Vec3 a, Vec3 b, Vec3 c, Vec3 d, float t) {
        return new Vec3(Mth.catmullrom(t, (float) (a.x - b.x), 0, (float) (c.x - b.x), (float) (d.x - b.x)) + b.x,
                Mth.catmullrom(t, (float) (a.y - b.y), 0, (float) (c.y - b.y), (float) (d.y - b.y)) + b.y,
                Mth.catmullrom(t, (float) (a.z - b.z), 0, (float) (c.z - b.z), (float) (d.z - b.z)) + b.z);
    }

    private static void quad(VertexConsumer vertices, PoseStack.Pose pose, Vec3 origin, Vec3 a, Vec3 b, Vec3 c, Vec3 d,
                             int color, float alphaA, float alphaB, float alphaC, float alphaD) {
        vertex(vertices, pose, origin, a, color, alphaA);
        vertex(vertices, pose, origin, b, color, alphaB);
        vertex(vertices, pose, origin, c, color, alphaC);
        vertex(vertices, pose, origin, d, color, alphaD);
    }

    private static void vertex(VertexConsumer vertices, PoseStack.Pose pose, Vec3 origin, Vec3 at, int color, float alpha) {
        vertices.addVertex(pose, (float) (at.x - origin.x), (float) (at.y - origin.y), (float) (at.z - origin.z))
                .setColor(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, Mth.clamp((int) (alpha * 255), 0, 255));
    }
}
