package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import grcmcs.minecraft.mods.pomkotsmechs.client.model.RockLargeEntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.RockLargeEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

public class RockLargeEntityRenderer extends PomkotsGeoEntityRenderer<RockLargeEntity, EntityRenderState> {
    public RockLargeEntityRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new RockLargeEntityModel());
//        this.scaleHeight = 2.0F;
//        this.scaleWidth = 2.0F;
    }
}
