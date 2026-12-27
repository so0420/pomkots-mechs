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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * GeckoLib only bakes cuboids, which cannot show the slanted and bevelled armour of the PMB09-PMB12 machines. Their
 * polygons come from assets/pomkotsmechs/meshes/(name).mesh (written by scripts/mechgen) and are put into the bones of
 * the baked GeckoLib model, in place of the one-pixel placeholder cube of each bone. Animation, culling, lighting and
 * render layers stay GeckoLib's.
 */
public final class PolyMeshModels {
    private record Slot(CuboidGeoBone bone, GeoCube full, GeoCube glow) {}

    /** Keyed by the baked model, so a resource reload (new instances) loads the meshes again. */
    private static final Map<BakedGeoModel, List<Slot>> ATTACHED = new WeakHashMap<>();

    private PolyMeshModels() {}

    public static BakedGeoModel attach(BakedGeoModel model, String name) {
        if (!ATTACHED.containsKey(model) && !model.isMissingno()) {
            ATTACHED.put(model, load(model, name));
        }
        return model;
    }

    /** Draws with only the glowing polygons in place; the emissive pass has no use for the others. */
    public static void withGlowOnly(BakedGeoModel model, Runnable render) {
        List<Slot> slots = ATTACHED.getOrDefault(model, List.of());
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
                for (int q = 0; q < quads.length; q++) {
                    quads[q] = readQuad(in);
                }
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

    private static GeoQuad readQuad(DataInputStream in) throws IOException {
        GeoVertex[] v = new GeoVertex[4];
        for (int i = 0; i < 4; i++) {
            v[i] = new GeoVertex(in.readFloat(), in.readFloat(), in.readFloat(), in.readFloat(), in.readFloat());
        }
        float nx = in.readFloat();
        float ny = in.readFloat();
        float nz = in.readFloat();
        return new GeoQuad(v, nx, ny, nz, Direction.getApproximateNearest(nx, ny, nz));
    }
}
