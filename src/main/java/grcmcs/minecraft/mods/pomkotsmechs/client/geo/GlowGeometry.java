package grcmcs.minecraft.mods.pomkotsmechs.client.geo;

import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.GeoVertex;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.util.RenderUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Draws models with one glow texture and leaves out every quad that can only show texels below the alpha cutout. The
 * shader discards those texels (no colour, no depth), so the picture is the same.
 * <p>
 * Relies on the texture having a single mip level and a nearest/repeat sampler, like every DynamicTexture.
 */
public final class GlowGeometry {
    /** The 0.1 cutout discards an alpha of up to 25 of 255. A texel of exactly 25 is still kept as a margin. */
    private static final int MIN_ALPHA = 25;

    private final int width;
    private final int height;
    private final BitSet visible;
    /** Keyed by the baked model, so a resource reload (new instances) selects the quads again. */
    private final Map<BakedGeoModel, Bone[]> models = new WeakHashMap<>();

    /** {@code cubes} is null for a kind of bone that draws itself. */
    private record Bone(GeoBone bone, GeoCube @Nullable [] cubes, Bone[] children) {}

    /** @param pixels the glow texture row by row, alpha in the highest byte */
    public GlowGeometry(int[] pixels, int width, int height) {
        this.width = width;
        this.height = height;
        this.visible = new BitSet(pixels.length);

        for (int i = 0; i < pixels.length; i++) {
            if ((pixels[i] >>> 24) >= MIN_ALPHA) {
                visible.set(i);
            }
        }
    }

    /** BakedGeoModel.render without the invisible quads. Bone and locator listeners are still told every position. */
    public void render(BakedGeoModel model, RenderPassInfo<?> pass, VertexConsumer vertices, int light, int overlay, int color) {
        Bone[] bones = models.get(model);
        if (bones == null) {
            bones = select(model.topLevelBones());
            models.put(model, bones);
        }
        renderBones(bones, pass, pass.poseStack(), vertices, light, overlay, color);
    }

    /** GeoBone.positionAndRender and renderChildren, which do the same for every level. */
    private static void renderBones(Bone[] bones, RenderPassInfo<?> pass, PoseStack poseStack, VertexConsumer vertices, int light, int overlay, int color) {
        for (Bone entry : bones) {
            GeoBone bone = entry.bone;
            poseStack.pushPose();
            RenderUtil.prepMatrixForBoneAndUpdateListeners(poseStack, bone, pass);
            if (entry.cubes == null) {
                bone.render(pass, poseStack, vertices, light, overlay, color);
            } else if (bone.frameSnapshot == null || !bone.frameSnapshot.isHidden()) {
                for (GeoCube cube : entry.cubes) {
                    poseStack.pushPose();
                    cube.render(poseStack, vertices, light, overlay, color);
                    poseStack.popPose();
                }
            }
            if (bone.frameSnapshot == null || !bone.frameSnapshot.areChildrenHidden()) {
                renderBones(entry.children, pass, poseStack, vertices, light, overlay, color);
            }
            poseStack.popPose();
        }
    }

    private Bone[] select(GeoBone[] bones) {
        Bone[] selected = new Bone[bones.length];
        for (int i = 0; i < bones.length; i++) {
            GeoCube[] cubes = bones[i] instanceof CuboidGeoBone cuboids ? select(cuboids.cubes) : null;
            selected[i] = new Bone(bones[i], cubes, select(bones[i].children()));
        }
        return selected;
    }

    private GeoCube[] select(GeoCube[] cubes) {
        List<GeoCube> selected = new ArrayList<>();
        for (GeoCube cube : cubes) {
            List<GeoQuad> quads = new ArrayList<>();
            for (GeoQuad quad : cube.quads()) {
                if (quad != null && canShow(quad)) {
                    quads.add(quad);
                }
            }
            if (!quads.isEmpty()) {
                selected.add(new GeoCube(quads.toArray(GeoQuad[]::new), cube.pivot(), cube.rotation(), cube.size(), cube.hasRotation()));
            }
        }
        return selected.toArray(GeoCube[]::new);
    }

    /** Tests the box around the quad's texture coordinates plus one texel on every side for rounding. */
    private boolean canShow(GeoQuad quad) {
        float minU = Float.POSITIVE_INFINITY;
        float minV = Float.POSITIVE_INFINITY;
        float maxU = Float.NEGATIVE_INFINITY;
        float maxV = Float.NEGATIVE_INFINITY;
        for (GeoVertex vertex : quad.vertices()) {
            // also true for NaN: outside the texture nothing is assumed
            if (!(vertex.texU() >= 0 && vertex.texU() <= 1 && vertex.texV() >= 0 && vertex.texV() <= 1)) {
                return true;
            }
            minU = Math.min(minU, vertex.texU());
            minV = Math.min(minV, vertex.texV());
            maxU = Math.max(maxU, vertex.texU());
            maxV = Math.max(maxV, vertex.texV());
        }
        int firstX = (int) Math.floor((double) minU * width) - 1;
        int lastX = (int) Math.floor((double) maxU * width) + 1;
        int firstY = (int) Math.floor((double) minV * height) - 1;
        int lastY = (int) Math.floor((double) maxV * height) + 1;
        for (int y = firstY; y <= lastY; y++) {
            int row = Math.floorMod(y, height) * width;
            for (int x = firstX; x <= lastX; x++) {
                if (visible.get(row + Math.floorMod(x, width))) {
                    return true;
                }
            }
        }
        return false;
    }
}
