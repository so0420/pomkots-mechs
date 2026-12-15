package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import grcmcs.minecraft.mods.pomkotsmechs.client.model.MineEntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.MineEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

public class MineEntityRenderer extends PomkotsGeoEntityRenderer<MineEntity, EntityRenderState> {
    public MineEntityRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new MineEntityModel());
//        this.scaleHeight = 2.0F;
//        this.scaleWidth = 2.0F;
    }
}
