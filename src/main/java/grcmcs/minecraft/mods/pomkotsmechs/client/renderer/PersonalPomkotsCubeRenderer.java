package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.renderer.GeoBlockRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.block.PersonalPomkotsCubeBlockEntity;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.PersonalPomkotsCubeModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;

public class PersonalPomkotsCubeRenderer extends GeoBlockRenderer<PersonalPomkotsCubeBlockEntity, BlockEntityRenderState> {
    public PersonalPomkotsCubeRenderer(BlockEntityRendererProvider.Context context) {
        super(context, new PersonalPomkotsCubeModel());
    }

    @Override
    public int getViewDistance() {
        return 128;
    }
}
