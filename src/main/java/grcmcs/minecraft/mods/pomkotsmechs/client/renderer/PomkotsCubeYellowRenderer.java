package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.renderer.GeoBlockRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.block.PomkotsCubeBlockYellowEntity;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.PomkotsCubeYellowModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;

public class PomkotsCubeYellowRenderer extends GeoBlockRenderer<PomkotsCubeBlockYellowEntity, BlockEntityRenderState> {
    public PomkotsCubeYellowRenderer(BlockEntityRendererProvider.Context ctx) {
        super(ctx, new PomkotsCubeYellowModel());
    }
}
