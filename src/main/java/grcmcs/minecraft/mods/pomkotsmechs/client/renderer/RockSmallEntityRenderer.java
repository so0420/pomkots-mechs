package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import grcmcs.minecraft.mods.pomkotsmechs.client.model.RockSmallEntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.RockSmallEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

public class RockSmallEntityRenderer extends PomkotsGeoEntityRenderer<RockSmallEntity, EntityRenderState> {
    public RockSmallEntityRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new RockSmallEntityModel());
//        this.scaleHeight = 2.0F;
//        this.scaleWidth = 2.0F;
    }
}
