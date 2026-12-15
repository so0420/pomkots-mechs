package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.renderer.GeoBlockRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.block.PomkotsCubeBlockRedEntity;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.PomkotsCubeRedModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;

public class PomkotsCubeRedRenderer extends GeoBlockRenderer<PomkotsCubeBlockRedEntity, BlockEntityRenderState> {
    public PomkotsCubeRedRenderer(BlockEntityRendererProvider.Context ctx) {
        super(ctx, new PomkotsCubeRedModel());
    }
}
