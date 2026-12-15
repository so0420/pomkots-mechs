package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import grcmcs.minecraft.mods.pomkotsmechs.cutscene.CutsceneCameraEntity;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

public final class CutsceneCameraRenderer extends EntityRenderer<CutsceneCameraEntity, EntityRenderState> {
    public CutsceneCameraRenderer(EntityRendererProvider.Context context) { super(context); }
    @Override public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }
}
