package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.model.DefaultedItemGeoModel;
import com.geckolib.renderer.GeoArmorRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.items.WandererArmorItem;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;

public class WandererArmorItemRenderer extends GeoArmorRenderer<WandererArmorItem, HumanoidRenderState> {
    public WandererArmorItemRenderer() {
        super(new DefaultedItemGeoModel<>(Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "wandererarmor")));
        // Using DefaultedItemGeoModel like this puts our 'location' as item/armor/example armor in the assets folders.
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<HumanoidRenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);

        if (renderPassInfo.renderState().isCrouching) {
            var body = snapshots.get("armorBody").orElse(null);
            if (body != null) {
                body.setRotX(body.getRotX() - 0.2F);
                body.setTranslateZ(body.getTranslateZ() + 2F);
            }
        }
    }
}
