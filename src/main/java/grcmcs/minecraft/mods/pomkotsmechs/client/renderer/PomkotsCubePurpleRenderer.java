package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.renderer.GeoBlockRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.block.PomkotsCubeBlockPurpleEntity;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.PomkotsCubePurpleModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;

public class PomkotsCubePurpleRenderer extends GeoBlockRenderer<PomkotsCubeBlockPurpleEntity, BlockEntityRenderState> {
    public PomkotsCubePurpleRenderer(BlockEntityRendererProvider.Context ctx) {
        super(ctx, new PomkotsCubePurpleModel());
    }
}
