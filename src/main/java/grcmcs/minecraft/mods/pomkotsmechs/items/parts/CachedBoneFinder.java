package grcmcs.minecraft.mods.pomkotsmechs.items.parts;

import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

public class CachedBoneFinder {
    private BakedGeoModel model;
    private Map<String, GeoBone> cache = new WeakHashMap<>();

    public CachedBoneFinder() {
    }

    public void setModel(BakedGeoModel model) {
        if (this.model != model) {
            cache.clear();
            this.model = model;
        }
    }

    public GeoBone getBone(String name) {
        var bone = cache.get(name);

        if (bone == null) {
            var rawBone = model.getBone(name);
            if (rawBone != null) {
                bone = rawBone.get();
                cache.put(name, bone);
            }
        }

        return bone;
    }

    // PORT-NOTE(26.3): GeckoLib 5 GeoBones are immutable and shared, the per-frame animated values only live in transient
    // BoneSnapshots. The mech renderer stores them here (BasePartsItemRenderer.captureMechBones) so parts can copy them.
    private final Map<String, float[]> boneValues = new HashMap<>();

    public void setBoneValues(String name, float posX, float posY, float posZ, float rotX, float rotY, float rotZ) {
        float[] v = boneValues.computeIfAbsent(name, k -> new float[6]);
        v[0] = posX;
        v[1] = posY;
        v[2] = posZ;
        v[3] = rotX;
        v[4] = rotY;
        v[5] = rotZ;
    }

    /** How far the arms or legs part whose render state is being built is from its place: 0 attached, 1 gone. */
    private float limbsAway;

    public void setLimbsAway(float away) {
        limbsAway = away;
    }

    public float getLimbsAway() {
        return limbsAway;
    }

    /** How far the mech is folded into a jet: 0 walking, 1 aircraft. Only a mech with the PMB13 torso folds. */
    private float jetPlane;
    /** How far its wings are spread; they also open in GERWALK mode. */
    private float jetWings;
    private boolean jetBoost;

    public void setJetFold(float plane, float wings, boolean boost) {
        jetPlane = plane;
        jetWings = wings;
        jetBoost = boost;
    }

    public float getJetPlane() {
        return jetPlane;
    }

    public float getJetWings() {
        return jetWings;
    }

    public boolean isJetBoost() {
        return jetBoost;
    }

    /** {posX, posY, posZ, rotX, rotY, rotZ} (absolute rotations like 4.x GeoBone), or null if never captured. */
    public float[] getBoneValues(String name) {
        return boneValues.get(name);
    }
}
