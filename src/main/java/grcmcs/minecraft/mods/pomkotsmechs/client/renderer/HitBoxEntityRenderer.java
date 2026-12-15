package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.legacy.HitBoxEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;

public class HitBoxEntityRenderer extends EntityRenderer<HitBoxEntity, EntityRenderState> {
    public HitBoxEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public EntityRenderState createRenderState() {
        return new EntityRenderState();
    }

//    @Override
//    public boolean shouldRender(HitBoxEntity entity, Frustum frustum, double x, double y, double z) {
//        // 当たり判定はレンダリングしないが、判定が必要な場合はここで処理
//        return false; // 描画は常に無効
//    }

    @Override
    public void submit(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
//        poseStack.pushPose();
//
//        // ブロックの大きさや位置の調整
//        poseStack.translate(-0.1D, 0.0D, -0.1D); // 中心に合わせる
//
//        // キューブのモデルをレンダリング (例えば、STONEブロック)
//        BlockState blockState = Blocks.STONE.defaultBlockState();
//        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(blockState, poseStack, bufferSource, packedLight, OverlayTexture.NO_OVERLAY);
//
//        poseStack.popPose();
        super.submit(state, poseStack, submitNodeCollector, camera);
    }
}
