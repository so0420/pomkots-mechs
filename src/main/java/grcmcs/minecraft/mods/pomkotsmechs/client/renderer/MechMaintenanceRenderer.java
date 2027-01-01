package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.constant.dataticket.DataTicket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.MechMaintenance;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.Pmvc01Entity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Draws what works on a mech in the workbench: a swarm of nano repair bots welding the armour, and the supply robot that
 * flies in and pushes crates of ammo and fuel into it. Everything is built from boxes and is a function of the job's
 * progress alone, so all players see the same thing. Positions are blocks from the mech's feet along the world axes.
 */
final class MechMaintenanceRenderer {
    private static final Identifier WHITE = PomkotsMechs.id("textures/entity/white.png");

    record Frame(float repair, float supply, int supplyTargets, float now, int seed) {
        boolean active() {
            return repair >= 0 || supply >= 0;
        }
    }

    static final DataTicket<Frame> FRAME = DataTicket.create("pomkotsmechs_maintenance", Frame.class);

    private MechMaintenanceRenderer() {}

    static Frame captureFrame(Pmvc01Entity mech, float partialTick) {
        return new Frame(mech.getJobElapsed(mech.getRepairEndTime(), partialTick),
                mech.getJobElapsed(mech.getSupplyEndTime(), partialTick), mech.getSupplyTargets(),
                mech.tickCount + partialTick, mech.getId());
    }

    /** @param bones position of a mech bone in this frame */
    static void render(PoseStack poseStack, Frame frame, Function<String, Vector3f> bones, int light, SubmitNodeCollector collector) {
        if (!frame.active()) return;
        Canvas canvas = new Canvas(light);
        if (frame.repair() >= 0) drawNanoBots(canvas, frame, bones);
        if (frame.supply() >= 0) drawSupplyRobot(canvas, frame, bones);

        if (!canvas.boxes.isEmpty()) collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(WHITE), (pose, vertices) -> canvas.boxes.forEach(box -> box.draw(pose, vertices)));
        if (!canvas.glows.isEmpty()) collector.submitCustomGeometry(poseStack, RenderTypes.lightning(), (pose, vertices) -> canvas.glows.forEach(glow -> glow.draw(pose, vertices)));
    }

    // ---- nano repair bots ----

    private static final int BOTS = 28;
    private static final float BOT_STOP_TICKS = 64;
    private static final float BOT_FLY_TICKS = 24;
    private static final float BOT_ARRIVE_TICKS = 36;
    private static final String[] WORK_BONES = {
            "head", "body", "body_parts", "spine", "right_shoulder", "right_upper_arm", "right_lower_arm", "right_hand",
            "left_shoulder", "left_upper_arm", "left_lower_arm", "left_hand", "backpack",
            "right_upper_leg", "right_lower_leg", "right_foot", "left_upper_leg", "left_lower_leg", "left_foot"
    };

    private static void drawNanoBots(Canvas canvas, Frame frame, Function<String, Vector3f> bones) {
        for (int bot = 0; bot < BOTS; bot++) {
            int seed = frame.seed() * 31 + bot;
            float time = frame.repair() + bot * BOT_STOP_TICKS / BOTS * 5;
            int stop = (int) (time / BOT_STOP_TICKS);
            float inStop = time - stop * BOT_STOP_TICKS;

            Vector3f work = workPoint(bones, seed, stop);
            Vector3f station = station(work, seed, stop);
            float fly = Mth.clamp(inStop / BOT_FLY_TICKS, 0, 1);
            Vector3f at = station;
            if (fly < 1) {
                Vector3f previous = station(workPoint(bones, seed, stop - 1), seed, stop - 1);
                at = around(previous, station, smooth(fly));
            }
            float phase = frame.repair() * 0.35F + bot * 1.7F;
            at = new Vector3f(at).add(Mth.sin(phase) * 0.07F, Mth.cos(phase * 1.3F) * 0.07F, Mth.sin(phase * 0.8F) * 0.07F);

            // in from above at the start, away again at the end
            float outside = Math.max(1 - frame.repair() / BOT_ARRIVE_TICKS,
                    1 - (MechMaintenance.JOB_TICKS - frame.repair()) / BOT_ARRIVE_TICKS);
            outside = Mth.clamp(outside * 1.4F - 0.4F * random(seed, 7), 0, 1);
            if (outside >= 1) continue;
            if (outside > 0) {
                float angle = random(seed, 8) * Mth.TWO_PI;
                at.add(new Vector3f(Mth.cos(angle) * 9, 7 + 3 * random(seed, 9), Mth.sin(angle) * 9).mul(outside * outside));
            }

            boolean welding = fly >= 1 && outside == 0;
            drawNanoBot(canvas, at, work, welding, phase);
        }
    }

    private static void drawNanoBot(Canvas canvas, Vector3f at, Vector3f work, boolean welding, float phase) {
        Matrix4f m = facing(at, work);
        canvas.box(m, -0.10F, -0.07F, -0.14F, 0.10F, 0.07F, 0.12F, 0xD8DEE4);
        canvas.box(m, -0.07F, 0.07F, -0.10F, 0.07F, 0.11F, 0.05F, 0xF2A62B);
        canvas.box(m, -0.025F, -0.06F, 0.12F, 0.025F, -0.01F, 0.26F, 0x4A5058);
        canvas.light(m, -0.05F, 0.00F, 0.12F, 0.05F, 0.05F, 0.14F, 0x6CF5FF);
        float flap = 0.04F * Mth.sin(phase * 9);
        for (int side = -1; side <= 1; side += 2) {
            canvas.box(m, side * 0.10F, 0.01F, -0.05F, side * 0.24F, 0.03F, 0.05F, 0x5A626C);
            canvas.box(m, side * 0.20F - 0.10F, 0.05F + flap, -0.10F, side * 0.20F + 0.10F, 0.06F + flap, 0.10F, 0x9BE7F0);
        }

        if (welding) {
            float flicker = 0.55F + 0.45F * Mth.sin(phase * 7) * Mth.sin(phase * 11);
            Vector3f nozzle = m.transformPosition(new Vector3f(0, -0.035F, 0.26F));
            canvas.beam(nozzle, work, 0.025F, 0x8FF3FF, 0.5F + 0.4F * flicker);
            canvas.flash(work, 0.10F + 0.16F * flicker, 0xFFF3B0, 0.9F * flicker);
            canvas.flash(work, 0.28F * flicker, 0x59C8FF, 0.45F);
        }
    }

    /** A point on the armour near one of the mech's bones. */
    private static Vector3f workPoint(Function<String, Vector3f> bones, int seed, int stop) {
        int pick = seed + stop * 101;
        Vector3f bone = bones.apply(WORK_BONES[(int) (random(pick, 1) * WORK_BONES.length)]);
        float angle = random(pick, 2) * Mth.TWO_PI;
        return new Vector3f(bone).add(Mth.cos(angle) * 0.6F, (random(pick, 3) - 0.5F) * 0.8F, Mth.sin(angle) * 0.6F);
    }

    /** Where a bot hovers while it works on the point: a little further out. */
    private static Vector3f station(Vector3f work, int seed, int stop) {
        int pick = seed + stop * 101;
        float angle = (float) Mth.atan2(work.z, work.x) + (random(pick, 4) - 0.5F) * 0.9F;
        float distance = 0.9F + 0.7F * random(pick, 5);
        return new Vector3f(work).add(Mth.cos(angle) * distance, (random(pick, 6) - 0.3F) * 0.8F, Mth.sin(angle) * distance);
    }

    // ---- supply robot ----

    private static final int HULL = 0xE8A317;
    private static final int HULL_DARK = 0xB87A0C;
    private static final int METAL = 0x565D66;
    private static final int DARK = 0x24272C;
    private static final int AMMO = 0x55663A;
    private static final int FUEL = 0xC23A2B;

    private static void drawSupplyRobot(Canvas canvas, Frame frame, Function<String, Vector3f> bones) {
        float loading = frame.supply() - MechMaintenance.SUPPLY_TRAVEL_TICKS;
        int load = Mth.clamp(Mth.floor(loading / MechMaintenance.SUPPLY_LOAD_TICKS), 0, MechMaintenance.LOADS - 1);
        float cycle = Mth.clamp(loading / MechMaintenance.SUPPLY_LOAD_TICKS - load, 0, 1);
        if (loading < 0) cycle = 0;

        int slot = MechMaintenance.targetOfLoad(frame.supplyTargets(), load);
        int previousSlot = MechMaintenance.targetOfLoad(frame.supplyTargets(), Math.max(0, load - 1));
        Vector3f target = supplyPoint(bones, slot);
        Vector3f at = supplyStation(target);
        float outside = 0;
        if (previousSlot != slot) at = around(supplyStation(supplyPoint(bones, previousSlot)), at, smooth(cycle / 0.3F));
        if (loading < 0) outside = -loading / MechMaintenance.SUPPLY_TRAVEL_TICKS;
        float left = MechMaintenance.JOB_TICKS - frame.supply();
        if (left < MechMaintenance.SUPPLY_TRAVEL_TICKS) {
            outside = 1 - left / MechMaintenance.SUPPLY_TRAVEL_TICKS;
            cycle = 1;
        }
        if (outside > 0) {
            float distance = 26 * outside * outside;
            float reach = Math.max(0.1F, Mth.sqrt(at.x * at.x + at.z * at.z));
            at.add(at.x / reach * distance, 11 * outside * outside, at.z / reach * distance);
        }
        at.y += 0.08F * Mth.sin(frame.now() * 0.15F);

        boolean fuel = slot == Pmvc01Entity.INV_FUEL;
        Matrix4f m = facing(at, new Vector3f(target.x, at.y, target.z));
        m.rotateX(outside * 0.25F).rotateZ(0.03F * Mth.sin(frame.now() * 0.11F));
        drawSupplyHull(canvas, m, frame.now(), fuel);

        // the right arm takes a crate from the rack and pushes it into the mech, the left one steadies the mech
        Vector3f rest = m.transformPosition(new Vector3f(0.75F, -0.25F, 1.15F));
        Vector3f rack = m.transformPosition(new Vector3f(0.45F, 1.0F, -0.55F));
        Vector3f front = m.transformPosition(new Vector3f(0.35F, 0.35F, 1.45F));
        float insert = (float) MechMaintenance.SUPPLY_INSERT_TICK / MechMaintenance.SUPPLY_LOAD_TICKS;
        Vector3f hand;
        if (cycle < 0.22F) hand = between(rest, rack, smooth(cycle / 0.22F));
        else if (cycle < 0.28F) hand = rack;
        else if (cycle < 0.46F) hand = between(rack, front, smooth((cycle - 0.28F) / 0.18F));
        else if (cycle < insert) hand = between(front, target, smooth((cycle - 0.46F) / (insert - 0.46F)));
        else if (cycle < insert + 0.08F) hand = target;
        else hand = between(target, rest, smooth((cycle - insert - 0.08F) / (0.92F - insert)));
        Vector3f otherRest = m.transformPosition(new Vector3f(-0.75F, -0.25F, 1.15F));
        Vector3f brace = m.transformPosition(new Vector3f(-0.7F, 0.15F, 1.9F));
        float bracing = smooth((cycle - 0.34F) / 0.12F) - smooth((cycle - insert - 0.08F) / 0.12F);
        drawArm(canvas, m, 1, hand);
        drawArm(canvas, m, -1, between(otherRest, brace, bracing));

        if (cycle > 0.24F && cycle < insert + 0.04F) {
            Matrix4f crate = new Matrix4f(m).setTranslation(hand);
            float size = 1 - 0.6F * smooth((cycle - insert + 0.03F) / 0.07F);
            drawCrate(canvas, crate.scale(size), fuel);
        }
        float since = (cycle - insert) * MechMaintenance.SUPPLY_LOAD_TICKS;
        if (since >= 0 && since < 9) {
            float fade = 1 - since / 9;
            canvas.flash(target, 0.35F + since * 0.11F, fuel ? 0xFF8A4A : 0xFFE08A, 0.9F * fade);
            canvas.flash(target, 0.2F + since * 0.05F, 0xFFFFFF, fade);
        }
    }

    private static void drawSupplyHull(Canvas canvas, Matrix4f m, float now, boolean fuel) {
        canvas.box(m, -0.80F, -0.50F, -0.75F, 0.80F, 0.45F, 0.70F, HULL);
        canvas.box(m, -0.60F, -0.72F, -0.60F, 0.60F, -0.50F, 0.55F, DARK);
        canvas.box(m, -0.70F, 0.45F, -0.10F, 0.70F, 0.55F, 0.60F, HULL_DARK);
        for (int i = 0; i < 4; i++) {
            canvas.box(m, -0.62F + i * 0.36F, -0.45F, 0.70F, -0.46F + i * 0.36F, -0.18F, 0.72F, DARK);
        }
        // head with visor
        canvas.box(m, -0.35F, 0.55F, 0.10F, 0.35F, 0.95F, 0.60F, METAL);
        canvas.box(m, -0.39F, 0.88F, 0.06F, 0.39F, 0.99F, 0.66F, HULL);
        canvas.light(m, -0.27F, 0.66F, 0.60F, 0.27F, 0.80F, 0.63F, 0x66F0FF);
        // beacon
        canvas.box(m, 0.18F, 0.99F, 0.20F, 0.28F, 1.06F, 0.30F, DARK);
        boolean lit = Mth.sin(now * 0.5F) > 0;
        canvas.light(m, 0.17F, 1.06F, 0.19F, 0.29F, 1.18F, 0.31F, lit ? 0xFF8C1A : 0x6B3A10);
        if (lit) canvas.flash(m.transformPosition(new Vector3f(0.23F, 1.12F, 0.25F)), 0.35F, 0xFF8C1A, 0.5F);
        // rack with crates on the back
        canvas.box(m, -0.75F, 0.45F, -0.85F, 0.75F, 0.52F, -0.15F, METAL);
        for (int side = -1; side <= 1; side += 2) canvas.box(m, side * 0.68F - 0.05F, 0.52F, -0.86F, side * 0.68F + 0.05F, 1.10F, -0.76F, METAL);
        canvas.box(m, -0.73F, 0.62F, -0.87F, 0.73F, 0.70F, -0.81F, HULL_DARK);
        // exhaust grille, the face seen while it works
        canvas.box(m, -0.55F, -0.30F, -0.78F, 0.55F, 0.25F, -0.75F, DARK);
        for (int i = 0; i < 3; i++) canvas.light(m, -0.48F, -0.22F + i * 0.17F, -0.80F, 0.48F, -0.16F + i * 0.17F, -0.78F, 0x9BE9FF);
        drawCrate(canvas, new Matrix4f(m).translate(-0.42F, 0.74F, -0.50F), !fuel);
        drawCrate(canvas, new Matrix4f(m).translate(0.34F, 0.74F, -0.50F), fuel);
        // thrusters
        for (int x = -1; x <= 1; x += 2) {
            for (int z = -1; z <= 1; z += 2) {
                canvas.box(m, x * 0.95F - 0.17F, -0.62F, z * 0.55F - 0.17F, x * 0.95F + 0.17F, -0.25F, z * 0.55F + 0.17F, METAL);
                canvas.light(m, x * 0.95F - 0.12F, -0.65F, z * 0.55F - 0.12F, x * 0.95F + 0.12F, -0.62F, z * 0.55F + 0.12F, 0x9BE9FF);
                Vector3f nozzle = m.transformPosition(new Vector3f(x * 0.95F, -0.64F, z * 0.55F));
                float length = 0.55F + 0.12F * Mth.sin(now * 2.3F + x + 2 * z);
                canvas.beam(nozzle, m.transformPosition(new Vector3f(x * 0.95F, -0.64F - length, z * 0.55F)), 0.11F, 0x4FC3FF, 0.45F);
            }
        }
    }

    private static void drawArm(Canvas canvas, Matrix4f m, int side, Vector3f hand) {
        Vector3f shoulder = m.transformPosition(new Vector3f(side * 0.92F, 0.10F, 0.35F));
        canvas.box(m, side * 0.92F - 0.16F, -0.08F, 0.18F, side * 0.92F + 0.16F, 0.28F, 0.52F, HULL_DARK);
        // elbow below the straight line, so that the arm folds and stretches
        float reach = shoulder.distance(hand);
        Vector3f elbow = between(shoulder, hand, 0.5F).add(0, -Math.max(0, 0.9F - reach * 0.3F), 0)
                .add(m.transformDirection(new Vector3f(side * 0.25F, 0, 0)));
        canvas.rod(shoulder, elbow, 0.10F, METAL);
        canvas.rod(elbow, hand, 0.07F, 0x8C95A0);
        canvas.box(new Matrix4f(m).setTranslation(elbow), -0.13F, -0.13F, -0.13F, 0.13F, 0.13F, 0.13F, HULL);
        Matrix4f grip = new Matrix4f(m).setTranslation(hand);
        canvas.box(grip, -0.12F, -0.12F, -0.14F, 0.12F, 0.12F, 0.00F, DARK);
        canvas.box(grip, -0.20F, -0.04F, -0.05F, -0.14F, 0.04F, 0.20F, METAL);
        canvas.box(grip, 0.14F, -0.04F, -0.05F, 0.20F, 0.04F, 0.20F, METAL);
    }

    private static void drawCrate(Canvas canvas, Matrix4f m, boolean fuel) {
        canvas.box(m, -0.24F, -0.20F, -0.28F, 0.24F, 0.20F, 0.28F, fuel ? FUEL : AMMO);
        canvas.box(m, -0.25F, -0.05F, -0.29F, 0.25F, 0.05F, 0.29F, fuel ? 0xE8E8E0 : 0xD8C04A);
        if (fuel) {
            canvas.box(m, -0.07F, 0.20F, -0.07F, 0.07F, 0.28F, 0.07F, DARK);
        } else {
            for (int i = -1; i <= 1; i++) canvas.box(m, i * 0.14F - 0.04F, 0.20F, -0.20F, i * 0.14F + 0.04F, 0.26F, 0.20F, 0xD9A441);
        }
    }

    private static Vector3f supplyPoint(Function<String, Vector3f> bones, int slot) {
        return new Vector3f(bones.apply(switch (slot) {
            case Pmvc01Entity.INV_WEAPON_RIGHT_HAND -> "weapon_right_arm";
            case Pmvc01Entity.INV_WEAPON_LEFT_HAND -> "weapon_left_arm";
            case Pmvc01Entity.INV_WEAPON_RIGHT_SHOULDER -> "weapon_right_shoulder";
            case Pmvc01Entity.INV_WEAPON_LEFT_SHOULDER -> "weapon_left_shoulder";
            default -> "extension_attachment_backpack";
        }));
    }

    private static Vector3f supplyStation(Vector3f target) {
        float distance = Math.max(0.1F, Mth.sqrt(target.x * target.x + target.z * target.z));
        float reach = 2.9F / distance;
        return new Vector3f(target.x * (1 + reach), Math.max(1.4F, target.y - 0.1F), target.z * (1 + reach));
    }

    // ---- helpers ----

    private static float random(int seed, int salt) {
        int h = seed * 0x9E3779B1 + salt * 0x85EBCA77;
        h = (h ^ h >>> 15) * 0xC2B2AE3D;
        h = (h ^ h >>> 13) * 0x27D4EB2F;
        return (h >>> 8 & 0xFFFF) / 65536.0F;
    }

    private static float smooth(float x) {
        x = Mth.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    private static Vector3f between(Vector3f a, Vector3f b, float t) {
        return new Vector3f(a).lerp(b, t);
    }

    /** From a to b around the mech instead of through it. */
    private static Vector3f around(Vector3f a, Vector3f b, float t) {
        float angleA = (float) Mth.atan2(a.z, a.x);
        float turn = (float) Mth.atan2(b.z, b.x) - angleA;
        turn -= Mth.TWO_PI * Math.round(turn / Mth.TWO_PI);
        float angle = angleA + turn * t;
        float bulge = Math.abs(turn) / Mth.PI * 1.2F * Mth.sin(t * Mth.PI);
        float radius = Mth.lerp(t, Mth.sqrt(a.x * a.x + a.z * a.z), Mth.sqrt(b.x * b.x + b.z * b.z)) + bulge;
        return new Vector3f(Mth.cos(angle) * radius, Mth.lerp(t, a.y, b.y), Mth.sin(angle) * radius);
    }

    /** Frame at a point with +z towards another one. */
    private static Matrix4f facing(Vector3f at, Vector3f to) {
        Vector3f direction = new Vector3f(to).sub(at);
        float yaw = (float) Mth.atan2(direction.x, direction.z);
        float pitch = (float) Mth.atan2(direction.y, Mth.sqrt(direction.x * direction.x + direction.z * direction.z));
        return new Matrix4f().translation(at).rotateY(yaw).rotateX(-pitch);
    }

    private record Quad(Vector3f[] corners, Vector3f normal, int color, int light) {
        void draw(PoseStack.Pose pose, VertexConsumer vertices) {
            for (Vector3f corner : corners) {
                vertices.addVertex(pose, corner.x, corner.y, corner.z).setColor(0xFF000000 | color).setUv(0.5F, 0.5F)
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, normal.x, normal.y, normal.z);
            }
        }
    }

    private record Glow(Vector3f[] corners, int color, float[] alphas) {
        void draw(PoseStack.Pose pose, VertexConsumer vertices) {
            for (int i = 0; i < 4; i++) vertex(pose, vertices, i);
            for (int i = 3; i >= 0; i--) vertex(pose, vertices, i);
        }

        private void vertex(PoseStack.Pose pose, VertexConsumer vertices, int i) {
            vertices.addVertex(pose, corners[i].x, corners[i].y, corners[i].z)
                    .setColor(color >> 16 & 0xFF, color >> 8 & 0xFF, color & 0xFF, Mth.clamp((int) (alphas[i] * 255), 0, 255));
        }
    }

    /** Collects the geometry of one frame; it is handed to the vertex buffers later. */
    private static final class Canvas {
        private static final int[][] FACES = {
                {0, 1, 3, 2}, {5, 4, 6, 7}, {4, 0, 2, 6}, {1, 5, 7, 3}, {2, 3, 7, 6}, {4, 5, 1, 0}
        };
        private static final float[][] NORMALS = {{0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}, {0, 1, 0}, {0, -1, 0}};

        private final List<Quad> boxes = new ArrayList<>();
        private final List<Glow> glows = new ArrayList<>();
        private final int light;

        private Canvas(int light) {
            this.light = light;
        }

        void box(Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, int color) {
            box(m, x0, y0, z0, x1, y1, z1, color, light);
        }

        void light(Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, int color) {
            box(m, x0, y0, z0, x1, y1, z1, color, LightCoordsUtil.FULL_BRIGHT);
        }

        private void box(Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, int color, int light) {
            Vector3f[] corners = new Vector3f[8];
            for (int i = 0; i < 8; i++) {
                corners[i] = m.transformPosition(new Vector3f(
                        (i & 1) == 0 ? Math.min(x0, x1) : Math.max(x0, x1), (i & 2) == 0 ? y0 : y1, (i & 4) == 0 ? z0 : z1));
            }
            for (int f = 0; f < 6; f++) {
                int[] face = FACES[f];
                Vector3f normal = m.transformDirection(new Vector3f(NORMALS[f])).normalize();
                boxes.add(new Quad(new Vector3f[]{corners[face[0]], corners[face[1]], corners[face[2]], corners[face[3]]}, normal, color, light));
            }
        }

        void rod(Vector3f from, Vector3f to, float half, int color) {
            box(facing(from, to), -half, -half, 0, half, half, from.distance(to), color);
        }

        void beam(Vector3f from, Vector3f to, float half, int color, float alpha) {
            Matrix4f m = facing(from, to);
            float length = from.distance(to);
            for (int i = 0; i < 2; i++) {
                float x = i == 0 ? half : 0;
                float y = half - x;
                glows.add(new Glow(new Vector3f[]{
                        m.transformPosition(new Vector3f(-x, -y, 0)), m.transformPosition(new Vector3f(x, y, 0)),
                        m.transformPosition(new Vector3f(x, y, length)), m.transformPosition(new Vector3f(-x, -y, length))
                }, color, new float[]{alpha, alpha, alpha * 0.3F, alpha * 0.3F}));
            }
        }

        /** Star of light: three crossed squares that fade towards two corners. */
        void flash(Vector3f at, float half, int color, float alpha) {
            for (int axis = 0; axis < 3; axis++) {
                Vector3f u = axis == 0 ? new Vector3f(half, 0, 0) : new Vector3f(0, half, 0);
                Vector3f v = axis == 1 ? new Vector3f(half, 0, 0) : new Vector3f(0, 0, half);
                if (axis == 2) u.set(0, half * 0.7F, half * 0.7F);
                if (axis == 2) v.set(half, 0, 0);
                for (int part = 0; part < 4; part++) {
                    Vector3f a = new Vector3f(part == 0 || part == 3 ? u : new Vector3f(u).negate());
                    Vector3f b = new Vector3f(part < 2 ? v : new Vector3f(v).negate());
                    glows.add(new Glow(new Vector3f[]{new Vector3f(at), new Vector3f(at).add(a),
                            new Vector3f(at).add(new Vector3f(a).add(b).mul(0.6F)), new Vector3f(at).add(b)}, color, new float[]{alpha, 0, 0, 0}));
                }
            }
        }
    }
}
