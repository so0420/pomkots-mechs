package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.renderer.GeoBlockRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.block.PomkotsCubeBlockEntity;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.PomkotsCubeModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;

public class PomkotsCubeRenderer extends GeoBlockRenderer<PomkotsCubeBlockEntity, BlockEntityRenderState> {
    public PomkotsCubeRenderer(BlockEntityRendererProvider.Context ctx) {
        super(ctx, new PomkotsCubeModel());
    }

//    /**
//     * 視錐台の外でもレンダー対象にする。
//     */
//    @Override
//    public boolean shouldRenderOffScreen(
//            PomkotsCubeBlockEntity blockEntity
//    ) {
//        return true;
//    }

    /**
     * BlockEntityRendererの描画距離。
     *
     * 128を返す場合、おおむね128ブロック以内が対象。
     */
    @Override
    public int getViewDistance() {
        return 128;
    }
}
