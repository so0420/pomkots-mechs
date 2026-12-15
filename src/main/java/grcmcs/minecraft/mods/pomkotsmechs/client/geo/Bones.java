package grcmcs.minecraft.mods.pomkotsmechs.client.geo;

import com.geckolib.animation.state.BoneSnapshot;

/** 26.3 port (GeckoLib 5): 4.4.9 bone rotations were absolute; 5.x snapshots are relative to the rest pose. */
public final class Bones {
    private Bones() {}

    public static void setRotX(BoneSnapshot s, float absRad) { s.setRotX(absRad - s.getBone().baseRotX()); }
    public static void setRotY(BoneSnapshot s, float absRad) { s.setRotY(absRad - s.getBone().baseRotY()); }
    public static void setRotZ(BoneSnapshot s, float absRad) { s.setRotZ(absRad - s.getBone().baseRotZ()); }
    public static float getRotX(BoneSnapshot s) { return s.getRotX() + s.getBone().baseRotX(); }
    public static float getRotY(BoneSnapshot s) { return s.getRotY() + s.getBone().baseRotY(); }
    public static float getRotZ(BoneSnapshot s) { return s.getRotZ() + s.getBone().baseRotZ(); }
    public static void setHidden(BoneSnapshot s, boolean h) { s.skipRender(h).skipChildrenRender(h); }
}
