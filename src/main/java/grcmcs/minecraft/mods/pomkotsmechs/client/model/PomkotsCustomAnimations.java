package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;

/**
 * 26.3 port (GeckoLib 5): GeoModel.setCustomAnimations no longer exists (guide geckolib.md §3.2).
 * Models that had it implement this interface instead; every renderer using such a model calls
 * {@link #apply} from its adjustModelBonesForRender, so the model keeps owning its bone logic as in 4.4.9.
 * Entity data the hook needs is captured into the render state in the model's addAdditionalStateData.
 * Bone rotations written here are absolute (4.4.9 semantics) through client.geo.Bones.
 */
public interface PomkotsCustomAnimations {
    void setCustomAnimations(RenderPassInfo<?> renderPassInfo, BoneSnapshots snapshots);

    static void apply(GeoModel<?> model, RenderPassInfo<?> renderPassInfo, BoneSnapshots snapshots) {
        if (model instanceof PomkotsCustomAnimations customAnimations) {
            customAnimations.setCustomAnimations(renderPassInfo, snapshots);
        }
    }
}
