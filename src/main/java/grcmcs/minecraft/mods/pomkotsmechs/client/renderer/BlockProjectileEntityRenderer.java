package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.BlockProjectileEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public class BlockProjectileEntityRenderer extends EntityRenderer<BlockProjectileEntity, BlockProjectileEntityRenderer.State> {
    private final ItemModelResolver itemRenderer;

    /** PORT-NOTE(26.3): render state holding the item model of the thrown block. */
    public static class State extends EntityRenderState {
        public final ItemStackRenderState item = new ItemStackRenderState();
    }

    public BlockProjectileEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemRenderer = context.getItemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BlockProjectileEntity entity, State renderState, float partialTicks) {
        super.extractRenderState(entity, renderState, partialTicks);
        this.itemRenderer.updateForNonLiving(renderState.item, new ItemStack(entity.getBlockState().getBlock()), ItemDisplayContext.NONE, entity);
    }

    @Override
    public void submit(State renderState, PoseStack stack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        stack.pushPose();
        stack.scale(1F, 1F, 1F);

        renderState.item.submit(stack, submitNodeCollector, renderState.lightCoords, OverlayTexture.NO_OVERLAY, 0);

        stack.popPose();
        super.submit(renderState, stack, submitNodeCollector, camera);
    }
}
