package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.BlockMassEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.state.BlockState;

public class BlockMassEntityRenderer extends EntityRenderer<BlockMassEntity, BlockMassEntityRenderer.State> {
    private static final BlockDisplayContext BLOCK_CTX = BlockDisplayContext.create();

    private final BlockModelResolver blockRenderer;

    /** PORT-NOTE(26.3): render state holding one block model per non-null entry of entity.getBlockStates(). */
    public static class State extends EntityRenderState {
        public BlockModelRenderState[][][] blocks = new BlockModelRenderState[0][][];
    }

    public BlockMassEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.blockRenderer = context.getBlockModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BlockMassEntity entity, State renderState, float partialTicks) {
        super.extractRenderState(entity, renderState, partialTicks);
        BlockState[][][] states = entity.getBlockStates();
        BlockModelRenderState[][][] blocks = new BlockModelRenderState[states.length][][];
        for (int x = 0; x < states.length; x++) {
            blocks[x] = new BlockModelRenderState[states[x].length][];
            for (int y = 0; y < states[x].length; y++) {
                blocks[x][y] = new BlockModelRenderState[states[x][y].length];
                for (int z = 0; z < states[x][y].length; z++) {
                    BlockState state = states[x][y][z];
                    if (state != null) {
                        BlockModelRenderState block = new BlockModelRenderState();
                        this.blockRenderer.update(block, state, BLOCK_CTX);
                        blocks[x][y][z] = block;
                    }
                }
            }
        }
        renderState.blocks = blocks;
    }

    @Override
    public void submit(State renderState, PoseStack stack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        BlockModelRenderState[][][] states = renderState.blocks;
//        stack.pushPose();
//
//        stack.translate(interpolatedPos.x, interpolatedPos.y, interpolatedPos.z);
        for (int x = 0; x < states.length; x++) {
            for (int y = 0; y < states[x].length; y++) {
                for (int z = 0; z < states[x][y].length; z++) {
                    BlockModelRenderState state = states[x][y][z];
                    if (state != null) {
                        stack.pushPose();
                        stack.translate(x - 2.0F, y, z - 2.0F); // 原点からのオフセット

                        // PORT-NOTE(26.3): 4.x forced RenderType.solid() for every block; the block model render state
                        // now uses the block's own render type.
                        state.submit(stack, submitNodeCollector, renderState.lightCoords, OverlayTexture.NO_OVERLAY, 0);

                        stack.popPose();
                    }
                }
            }
        }
//        stack.popPose();

    }
}
