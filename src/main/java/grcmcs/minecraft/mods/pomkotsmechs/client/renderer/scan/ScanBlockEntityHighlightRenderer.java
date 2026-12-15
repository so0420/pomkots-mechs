package grcmcs.minecraft.mods.pomkotsmechs.client.renderer.scan;

import com.mojang.blaze3d.vertex.PoseStack;
import grcmcs.minecraft.mods.pomkotsmechs.block.PomkotsCubeBlockPurpleEntity;
import grcmcs.minecraft.mods.pomkotsmechs.block.PomkotsCubeBlockRedEntity;
import grcmcs.minecraft.mods.pomkotsmechs.block.PomkotsCubeBlockYellowEntity;
import grcmcs.minecraft.mods.pomkotsmechs.block.ScanTargetBlockEntity;
import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.misc.LineBoxRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.misc.scan.ClientScanManager;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class ScanBlockEntityHighlightRenderer {

    private ScanBlockEntityHighlightRenderer() {
    }

    public static void render(
            PoseStack poseStack,
            Camera camera,
            SubmitNodeCollector collector
    ) {
        ClientLevel level = Minecraft.getInstance().level;

        if (level == null) {
            return;
        }
        if (Minecraft.getInstance().player == null) {
            return;
        }
        if (ClientScanManager.isBlockHighlightEmpty()) {
            return;
        }

        Vec3 cameraPos =
                camera.position();

        /*
         * 壁越し描画を明示。
         * PORT-NOTE(26.3): depth test off / no depth write now come from the SCAN_HIGHLIGHT_LINES pipeline
         * (RenderSystem state calls and endBatch no longer exist).
         */
        for (BlockPos pos
                : ClientScanManager.getHighlightedBlockEntities()) {

            BlockEntity blockEntity = level.getBlockEntity(pos);

            if (!(blockEntity
                    instanceof ScanTargetBlockEntity scanTarget)) {
                continue;
            }

            AABB renderBox = createHighlightBox(blockEntity)
                    .inflate(0.02D)
                    .move(
                            -cameraPos.x,
                            -cameraPos.y,
                            -cameraPos.z
                    );
            var color = getColor(blockEntity);

            collector.submitCustomGeometry(
                    poseStack,
                    ScanRenderTypes.SCAN_HIGHLIGHT_LINES,
                    (pose, consumer) -> LineBoxRenderer.renderLineBox(
                            pose,
                            consumer,
                            renderBox,
                            color[0],
                            color[1],
                            color[2],
                            0.65F,
                            ScanRenderTypes.SCAN_HIGHLIGHT_LINE_WIDTH
                    )
            );
        }
    }

    private static float[] getColor(BlockEntity be) {
        if (be instanceof PomkotsCubeBlockPurpleEntity) {
            return COLOR_PURPLE;
        } else if (be instanceof PomkotsCubeBlockRedEntity) {
            return COLOR_RED;
        } else if (be instanceof PomkotsCubeBlockYellowEntity) {
            return COLOR_YELLOW;
        } else {
            return COLOR_BLUE;
        }
    }

    private static final float[] COLOR_BLUE = {0.0F, 0.8F, 1.0F};
    private static final float[] COLOR_YELLOW = {1F, 1F, 0F};
    private static final float[] COLOR_RED = {1F, 0F, 0F};
    private static final float[] COLOR_PURPLE = {0.6F, 0F, 1.0F};

    private static AABB createHighlightBox(
            BlockEntity blockEntity
    ) {
        BlockPos pos =
                blockEntity.getBlockPos();

        /*
         * 当面は1ブロックサイズ。
         * 独自チェストが複数ブロックサイズなら、
         * BlockEntity側にAABBを返すメソッドを作る。
         */
        return new AABB(pos);
    }
}
