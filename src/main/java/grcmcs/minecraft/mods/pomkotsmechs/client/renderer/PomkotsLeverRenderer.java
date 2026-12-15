package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.renderer.GeoBlockRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.block.PomkotsLeverBlockEntity;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.PomkotsLeverModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;

public class PomkotsLeverRenderer extends GeoBlockRenderer<PomkotsLeverBlockEntity, BlockEntityRenderState> {
    public PomkotsLeverRenderer(BlockEntityRendererProvider.Context ctx) {
        super(ctx, new PomkotsLeverModel());
    }
}
