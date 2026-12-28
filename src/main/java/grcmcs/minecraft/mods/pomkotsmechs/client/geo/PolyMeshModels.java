package grcmcs.minecraft.mods.pomkotsmechs.client.geo;

import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.GeoVertex;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * GeckoLib only bakes cuboids, which cannot show the slanted and bevelled armour of the PMB09-PMB13 machines. Their
 * polygons come from assets/pomkotsmechs/meshes/(name).mesh (written by scripts/mechgen) and are put into the bones of
 * the baked GeckoLib model, in place of the one-pixel placeholder cube of each bone. Animation, culling, lighting and
 * render layers stay GeckoLib's.
 */
public final class PolyMeshModels {
    private record Slot(CuboidGeoBone bone, GeoCube full, GeoCube glow) {}

    /** {@code glows} is false when {@link #withGlowOnly} would leave nothing to draw. */
    private record Attached(List<Slot> slots, boolean glows) {}

    private static final Attached NOTHING_ATTACHED = new Attached(List.of(), true);
    /** 4 vertices of x, y, z, u, v and the normal. */
    private static final int QUAD_FLOATS = 4 * 5 + 3;
    private static final int CHUNK_QUADS = 512;

    /** Keyed by the baked model, so a resource reload (new instances) loads the meshes again. */
    private static final Map<BakedGeoModel, Attached> ATTACHED = new WeakHashMap<>();

    private PolyMeshModels() {}

    public static BakedGeoModel attach(BakedGeoModel model, String name) {
        if (!ATTACHED.containsKey(model) && !model.isMissingno()) {
            List<Slot> slots = load(model, name);
            ATTACHED.put(model, new Attached(slots, glows(model.topLevelBones(), slots)));
        }
        return model;
    }

    /** False when a glow-only pass over this model would not emit a single polygon. */
    public static boolean hasGlow(BakedGeoModel model) {
        return ATTACHED.getOrDefault(model, NOTHING_ATTACHED).glows;
    }

    /** Bones without a mesh keep their own cubes in the glow pass, so those count as well. */
    private static boolean glows(GeoBone[] bones, List<Slot> slots) {
        for (GeoBone bone : bones) {
            if (bone instanceof CuboidGeoBone cuboids) {
                boolean slotted = false;
                for (Slot slot : slots) {
                    if (slot.bone == bone) {
                        slotted = true;
                        if (slot.glow.quads().length > 0) {
                            return true;
                        }
                    }
                }
                if (!slotted && cuboids.cubes.length > 0) {
                    return true;
                }
            } else {
                return true;
            }
            if (glows(bone.children(), slots)) {
                return true;
            }
        }
        return false;
    }

    /** Draws with only the glowing polygons in place; the emissive pass has no use for the others. */
    public static void withGlowOnly(BakedGeoModel model, Runnable render) {
        List<Slot> slots = ATTACHED.getOrDefault(model, NOTHING_ATTACHED).slots;
        slots.forEach(slot -> slot.bone.cubes[0] = slot.glow);
        try {
            render.run();
        } finally {
            slots.forEach(slot -> slot.bone.cubes[0] = slot.full);
        }
    }

    private static List<Slot> load(BakedGeoModel model, String name) {
        Identifier id = PomkotsMechs.id("meshes/" + name + ".mesh");
        List<Slot> slots = new ArrayList<>();
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(
                Minecraft.getInstance().getResourceManager().getResourceOrThrow(id).open(), 1 << 16))) {
            int bones = in.readInt();
            for (int i = 0; i < bones; i++) {
                String boneName = in.readUTF();
                int glowing = in.readInt();
                GeoQuad[] quads = new GeoQuad[in.readInt()];
                readQuads(in, quads);
                GeoBone bone = model.getBone(boneName).orElse(null);
                if (bone instanceof CuboidGeoBone cuboids && cuboids.cubes.length == 1) {
                    slots.add(new Slot(cuboids, cube(quads), cube(Arrays.copyOf(quads, glowing))));
                    cuboids.cubes[0] = slots.getLast().full;
                } else {
                    PomkotsMechs.LOGGER.warn("Mesh {} has no matching bone {}", id, boneName);
                }
            }
        } catch (IOException e) {
            PomkotsMechs.LOGGER.error("Could not read mesh {}", id, e);
        }
        return slots;
    }

    private static GeoCube cube(GeoQuad[] quads) {
        return new GeoCube(quads, Vec3.ZERO, Vec3.ZERO, new Vec3(1, 1, 1));
    }

    /** Reads in chunks: one DataInputStream.readFloat per value took most of the loading time. */
    private static void readQuads(DataInputStream in, GeoQuad[] quads) throws IOException {
        int chunk = Math.min(quads.length, CHUNK_QUADS);
        byte[] bytes = new byte[chunk * QUAD_FLOATS * Float.BYTES];
        float[] values = new float[chunk * QUAD_FLOATS];
        FloatBuffer view = ByteBuffer.wrap(bytes).asFloatBuffer();
        for (int done = 0; done < quads.length; done += chunk) {
            int count = Math.min(chunk, quads.length - done);
            in.readFully(bytes, 0, count * QUAD_FLOATS * Float.BYTES);
            view.get(0, values, 0, count * QUAD_FLOATS);
            for (int q = 0; q < count; q++) {
                quads[done + q] = quad(values, q * QUAD_FLOATS);
            }
        }
    }

    private static GeoQuad quad(float[] values, int at) {
        GeoVertex[] v = new GeoVertex[4];
        for (int i = 0; i < 4; i++, at += 5) {
            v[i] = new GeoVertex(values[at], values[at + 1], values[at + 2], values[at + 3], values[at + 4]);
        }
        float nx = values[at];
        float ny = values[at + 1];
        float nz = values[at + 2];
        return new GeoQuad(v, nx, ny, nz, Direction.getApproximateNearest(nx, ny, nz));
    }
}
