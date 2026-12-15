package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.GenericPomkotsMonster;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.BaseBossEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.PomkotsVehicle;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.PomkotsVehicleBase;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.Pmvc01Entity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

/**
 * 26.3 port: rendering is split into extract (capture*: entity available, returns a {@link BarData} or null when
 * nothing is drawn) and submit (render*: draws the captured data through a {@link SubmitNodeCollector}).
 * GeckoLib renderers: {@code RenderUtils.putBars(renderState, RenderUtils.captureX(entity, ...))} in addRenderData,
 * then {@code RenderUtils.submitBars(renderPassInfo, renderTasks)} in postRenderPass (after super).
 */
public class RenderUtils {

    /** Which 1.20.1 draw method the captured data belongs to. */
    public enum BarKind { VEHICLE, BOSS, MOB, HEALTH, MARKING, LEGACY_HEALTH }

    /** Everything the 1.20.1 bar methods read from the entity. */
    public record BarData(BarKind kind, float heightOffset, float bbHeight, Vec3 position,
                          float hpRatio, float spRatio, boolean stunning, boolean inEvent,
                          int legacyFilledWidth, boolean legacyVehicle) {
    }

    public static final DataTicket<BarData> BARS = DataTicket.create("pomkotsmechs_bars", BarData.class);

    /** Stores the captured bars on a GeckoLib render state (no-op for null). */
    public static void putBars(GeoRenderState renderState, @Nullable BarData data) {
        if (data != null) {
            renderState.addGeckolibData(BARS, data);
        }
    }

    /** Submits the bars stored with {@link #putBars} (pose = entity origin, as in 1.20.1 render() after super.render). */
    public static void submitBars(RenderPassInfo<?> info, SubmitNodeCollector collector) {
        submitBars(info.getGeckolibData(BARS), info.poseStack(), collector, info.cameraState());
    }

    /**
     * Same as {@link #submitBars(RenderPassInfo, SubmitNodeCollector)} but with the GeckoLib model scale applied first:
     * for 1.20.1 call sites that drew inside actuallyRender (after super), where the pose was already scaled.
     */
    public static void submitBarsScaled(RenderPassInfo<?> info, SubmitNodeCollector collector, float scaleWidth, float scaleHeight) {
        PoseStack poseStack = info.poseStack();
        poseStack.pushPose();
        if (scaleWidth != 1 || scaleHeight != 1) {
            poseStack.scale(scaleWidth, scaleHeight, scaleWidth);
        }
        submitBars(info.getGeckolibData(BARS), poseStack, collector, info.cameraState());
        poseStack.popPose();
    }

    public static void submitBars(@Nullable BarData data, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (data == null) {
            return;
        }
        switch (data.kind()) {
            case VEHICLE -> renderVehicleBars(data, poseStack, collector, camera);
            case BOSS -> renderBossBars(data, poseStack, collector, camera);
            case MOB -> renderMobBars(data, poseStack, collector, camera);
            case HEALTH -> renderHealthBar(data, poseStack, collector, camera);
            case MARKING -> renderMarking(data, poseStack, collector, camera);
            case LEGACY_HEALTH -> renderAdditionalHud(data, poseStack, collector, camera);
        }
    }

    private static boolean isGuiHidden() {
        return Minecraft.getInstance().gui.hud.isHidden();
    }

    // 26.3 port: replaces poseStack.mulPose(erd.cameraOrientation()); the 26.3 camera orientation is the 1.20.1 one x rotY(180)
    private static void cameraOrientation(PoseStack poseStack, CameraRenderState camera) {
        poseStack.rotate(camera.orientation);
        poseStack.rotateDegrees(Axis.YP, 180.0F);
    }

    // ===== extraction =====

    public static @Nullable BarData captureAdditionalHud2(PomkotsVehicleBase entity, float heightOffset) {
        Minecraft client = Minecraft.getInstance();
        if (
                isGuiHidden()
                || !PomkotsMechs.CONFIG.enableHudHealthBar
                || entity.equals(client.player.getVehicle())
                || (entity instanceof Pmvc01Entity pmvc01 && !pmvc01.showCustomHealthBar())
        ) {
            return null;
        }

        double distance = client.gameRenderer.mainCamera().position().distanceTo(entity.position());
        if (distance > 64 * 64) {
            return null;
        }
        return captureVehicleBars(entity, heightOffset);
    }

    public static @Nullable BarData captureVehicleBars(PomkotsVehicleBase entity, float heightOffset) {
        if (isGuiHidden()) {
            return null;
        }
        return new BarData(BarKind.VEHICLE, heightOffset, entity.getBbHeight(), entity.position(),
                entity.getHealth() / entity.getMaxHealth(), 0, false, false, 0, false);
    }

    public static @Nullable BarData captureBossBars(BaseBossEntity entity, float heightOffset) {
        if (entity.getAiMode() == BaseBossEntity.AI_MODE_INACTIVE || isGuiHidden() || entity.tickCount < 5) {
            return null;
        }
        float spRatio = Math.min(entity.getStunPoint(), BaseBossEntity.STUN_STUN_START) / (float)BaseBossEntity.STUN_STUN_START;
        return new BarData(BarKind.BOSS, heightOffset, entity.getBbHeight(), entity.position(),
                entity.getHealth() / entity.getMaxHealth(), spRatio, entity.isStunning(), false, 0, false);
    }

    public static @Nullable BarData captureMobBars(GenericPomkotsMonster entity, float heightOffset) {
        if (isGuiHidden() || entity.tickCount < 5) {
            return null;
        }
        return new BarData(BarKind.MOB, heightOffset, entity.getBbHeight(), entity.position(),
                entity.getHealth() / entity.getMaxHealth(), 0, false, entity.isInEvent(), 0, false);
    }

    public static @Nullable BarData captureHealthBar(LivingEntity entity, float heightOffset) {
        if (isGuiHidden() || entity.tickCount < 5) {
            return null;
        }
        return new BarData(BarKind.HEALTH, heightOffset, entity.getBbHeight(), entity.position(),
                entity.getHealth() / entity.getMaxHealth(), 0, false, false, 0, false);
    }

    public static @Nullable BarData captureMarking(LivingEntity entity, float heightOffset) {
        if (isGuiHidden() || entity.tickCount < 5) {
            return null;
        }
        return new BarData(BarKind.MARKING, heightOffset, entity.getBbHeight(), entity.position(),
                0, 0, false, false, 0, false);
    }

    // ===== submission =====

    public static void renderVehicleBars(
            BarData data,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            CameraRenderState camera
    ) {
        poseStack.pushPose();

        // 頭の上
        poseStack.translate(0.0, data.bbHeight() + data.heightOffset(), 0.0);

        // カメラ向き
        cameraOrientation(poseStack, camera);

        // ===== 距離補正スケール =====
        Vec3 camPos = camera.pos;
        double dist = camPos.distanceTo(data.position());

        // ここが肝
        float baseScale = 0.002f;
        float scale = (float) (baseScale * dist);
        scale = Math.min(scale, 0.1F);
        poseStack.scale(-scale, -scale, scale);

        float barWidth = 40f;
        float barHeight = 3f;
        float gap = 3f;

        // ===== 値（仮）=====
        float hpRatio = data.hpRatio();
//        float spRatio = Math.min(entity.getStunPoint(), 100) / 100F;

        // Y位置
        float hpY = -(barHeight + gap);
        float spY = 0;

        collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, vc) -> {
            // HPバー
            drawBar(vc, pose, barWidth, barHeight, hpY, hpRatio,
                    0, 0, 0,
                    224, 224, 224);

//            // 特殊ゲージ
//            if (entity.isStunning()) {
//                drawBar(vc, pose, barWidth, barHeight, spY, spRatio,
//                        0, 0, 0,
//                        128, 0, 0);
//            } else {
//                drawBar(vc, pose, barWidth, barHeight, spY, spRatio,
//                        0, 0, 0,
//                        224, 224, 224);
//            }
        });

        poseStack.popPose();
    }

    public static void renderBossBars(
            BarData data,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            CameraRenderState camera
    ) {
        poseStack.pushPose();

        // 頭の上
        poseStack.translate(0.0, data.bbHeight() + data.heightOffset(), 0.0);

        // カメラ向き
        cameraOrientation(poseStack, camera);

        // ===== 距離補正スケール =====
        Vec3 camPos = camera.pos;
        double dist = camPos.distanceTo(data.position());

        // ここが肝
        float baseScale = 0.002f;
        float scale = (float) (baseScale * dist);
        poseStack.scale(-scale, -scale, scale);

        float barWidth = 40f;
        float barHeight = 3f;
        float gap = 3f;

        // ===== 値（仮）=====
        float hpRatio = data.hpRatio();
        float spRatio = data.spRatio();

        // Y位置
        float hpY = -(barHeight + gap);
        float spY = 0;

        collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, vc) -> {
            // HPバー
            drawBar(vc, pose, barWidth, barHeight, hpY, hpRatio,
                    0, 0, 0,
                    224, 224, 224);

            // 特殊ゲージ
            if (data.stunning()) {
                drawBar(vc, pose, barWidth, barHeight, spY, spRatio,
                        0, 0, 0,
                        128, 0, 0);
            } else {
                drawBar(vc, pose, barWidth, barHeight, spY, spRatio,
                        0, 0, 0,
                        224, 224, 224);
            }
        });

        poseStack.popPose();
    }

    public static void renderMobBars(
            BarData data,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            CameraRenderState camera
    ) {
        poseStack.pushPose();

        // 頭の上
        poseStack.translate(0.0, data.bbHeight() + data.heightOffset(), 0.0);

        // カメラ向き
        cameraOrientation(poseStack, camera);

        // ===== 距離補正スケール =====
        Vec3 camPos = camera.pos;
        double dist = camPos.distanceTo(data.position());

        // ここが肝
        float baseScale = 0.002f;
        float scale = (float) (baseScale * dist);
        poseStack.scale(-scale, -scale, scale);

        float barWidth = 20f;
        float barHeight = 3f;
        float gap = 3f;

        // ===== 値（仮）=====
        float hpRatio = data.hpRatio();

        // Y位置
        float hpY = -(barHeight + gap);

        // HPバー
        collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, vc) ->
                drawBar(vc, pose, barWidth, barHeight, hpY, hpRatio,
                        0, 0, 0,
                        224, 224, 224));

        poseStack.translate(0.0, -15, 0.0);

        if (data.inEvent()) {
            collector.submitCustomGeometry(poseStack, NO_DEPTH_TRIANGLES, (pose, vc2) ->
                    triangle(
                            vc2,
                            pose,
                            7F,
                            0F,
                            255, 0, 0, 255
                    ));
        }

        poseStack.popPose();
    }

    public static void renderHealthBar(
            BarData data,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            CameraRenderState camera
    ) {
        poseStack.pushPose();

        // 頭の上
        poseStack.translate(0.0, data.bbHeight() + data.heightOffset(), 0.0);

        // カメラ向き
        cameraOrientation(poseStack, camera);

        // ===== 距離補正スケール =====
        Vec3 camPos = camera.pos;
        double dist = camPos.distanceTo(data.position());

        // ここが肝
        float baseScale = 0.002f;
        float scale = (float) (baseScale * dist);
        poseStack.scale(-scale, -scale, scale);

        float barWidth = 20f;
        float barHeight = 3f;
        float gap = 3f;

        // ===== 値（仮）=====
        float hpRatio = data.hpRatio();

        // Y位置
        float hpY = -(barHeight + gap);

        // HPバー
        collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, vc) ->
                drawBar(vc, pose, barWidth, barHeight, hpY, hpRatio,
                        0, 0, 0,
                        224, 224, 224));

        poseStack.translate(0.0, -15, 0.0);

        poseStack.popPose();
    }

    public static void renderMarking(
            BarData data,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            CameraRenderState camera
    ) {
        poseStack.pushPose();

        poseStack.translate(0.0, data.bbHeight() + data.heightOffset(), 0.0);
        cameraOrientation(poseStack, camera);

        Vec3 camPos = camera.pos;
        double dist = camPos.distanceTo(data.position());
        float baseScale = 0.002f;
        float scale = (float) (baseScale * dist);

        poseStack.scale(-scale, -scale, scale);
        // 1.20.1 took poseStack.last() before this translate; the Pose object was mutated in place, so the triangle was drawn translated
        poseStack.translate(0.0, -15, 0.0);

        collector.submitCustomGeometry(poseStack, NO_DEPTH_TRIANGLES, (pose, vc2) ->
                triangle(
                        vc2,
                        pose,
                        7F,
                        0F,
                        255, 0, 0, 255
                ));

        poseStack.popPose();
    }

    private static void triangle(
            VertexConsumer vc,
            PoseStack.Pose pose,
            float size,
            float z,
            int r, int g, int b, int a
    ) {
        vc.addVertex(pose, 0, size/2, z).setColor(r,g,b,a);
        vc.addVertex(pose, -size, -size/2, z).setColor(r,g,b,a);
        vc.addVertex(pose, size, -size/2, z).setColor(r,g,b,a);
    }

    // 26.3 port: POSITION_COLOR, TRIANGLES, translucent, NO_DEPTH_TEST, NO_CULL (RenderStateShard composite -> pipeline)
    public static final RenderPipeline NO_DEPTH_TRIANGLES_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
                    .withLocation(Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "pipeline/no_depth_triangles"))
                    .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
                    .withDepthStencilState(Optional.empty())
                    .withCull(false)
                    .build());

    public static final RenderType NO_DEPTH_TRIANGLES =
            RenderType.create(
                    "no_depth_triangles",
                    RenderSetup.builder(NO_DEPTH_TRIANGLES_PIPELINE).createRenderSetup()
            );

    // 26.3 port: replaces the immediate-mode Tesselator draw of the legacy health bar
    // (POSITION_COLOR quads, blend on, depth test off).
    // PORT-NOTE(26.3): the 1.20.1 immediate draw inherited the global cull state; this pipeline draws without culling.
    public static final RenderPipeline NO_DEPTH_QUADS_PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
                    .withLocation(Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "pipeline/no_depth_quads"))
                    .withDepthStencilState(Optional.empty())
                    .withCull(false)
                    .build());

    public static final RenderType NO_DEPTH_QUADS =
            RenderType.create(
                    "no_depth_quads",
                    RenderSetup.builder(NO_DEPTH_QUADS_PIPELINE).createRenderSetup()
            );

    private static void drawBar(
            VertexConsumer vc,
            PoseStack.Pose pose,
            float width,
            float height,
            float y,
            float ratio,
            int bgR, int bgG, int bgB,
            int fgR, int fgG, int fgB
    ) {
        ratio = Mth.clamp(ratio, 0f, 1f);

        float left = -width;
        float right = width;
        float filledRight = left + (right - left) * ratio;

        // ===== 背景 =====
        quad(vc, pose, left, y, right, y + height, 1F, bgR, bgG, bgB, 128);

        // ===== 中身 =====
        quad(vc, pose, left, y, filledRight, y + height, -1F, fgR, fgG, fgB, 253);
    }

    private static void quad(
            VertexConsumer vc,
            PoseStack.Pose pose,
            float x1, float y1,
            float x2, float y2,
            float z,
            int r, int g, int b, int a
    ) {
        vc.addVertex(pose, x1, y1, z).setColor(r, g, b, a);
        vc.addVertex(pose, x1, y2, z).setColor(r, g, b, a);
        vc.addVertex(pose, x2, y2, z).setColor(r, g, b, a);
        vc.addVertex(pose, x2, y1, z).setColor(r, g, b, a);
    }

    // ここから↓は旧バージョン互換用

    public static @Nullable BarData captureAdditionalHud(LivingEntity entity) {
        Minecraft client = Minecraft.getInstance();

        if (!isGuiHidden()) {
            double distance = client.gameRenderer.mainCamera().position().distanceTo(entity.position());
            if (distance > 64 * 64) {
                return null;
            }

            if (!entity.equals(client.player.getVehicle())) {
                if (PomkotsMechs.CONFIG.enableHudHealthBar) {
                    // ヘルスバーの幅
                    int barWidth = 40;
                    int maxHealth = (int) entity.getMaxHealth();
                    int currentHealth = (int) entity.getHealth();
                    int healthBarWidth = (int) ((currentHealth / (float) maxHealth) * barWidth);
                    return new BarData(BarKind.LEGACY_HEALTH, 0, entity.getBbHeight(), entity.position(),
                            0, 0, false, false, healthBarWidth, entity instanceof PomkotsVehicle);
                }
            }
        }
        return null;
    }

    public static void renderAdditionalHud(BarData data, PoseStack matrixStack, SubmitNodeCollector collector, CameraRenderState camera) {
        renderHealthBar(matrixStack, data, collector, camera);
    }

    // PORT-NOTE(26.3): the unused private renderTargetLock/renderTargetLockTexture/addQuadTex (immediate-mode crosshair
    // textures, never called in 1.20.1) were removed: the Tesselator/RenderSystem immediate mode no longer exists.

    private static void renderHealthBar(PoseStack matrixStack, BarData data, SubmitNodeCollector collector, CameraRenderState camera) {
        // エンティティの上にヘルスバーを表示
        matrixStack.pushPose(); // 現在のレンダリング状態を保存
        matrixStack.translate(0, data.bbHeight() + 2.0, 0); // エンティティの頭上に移動
        matrixStack.scale(-0.1F, -0.1F, -0.1F);
        cameraOrientation(matrixStack, camera); // カメラの向きに合わせて回転

        // ヘルスバーの幅や高さ
        int barWidth = 40;
        int barHeight = 3;
        int healthBarWidth = data.legacyFilledWidth();

        // 描画する (位置と色を使うパイプライン、ブレンド有効、深度テスト無効)
        collector.submitCustomGeometry(matrixStack, NO_DEPTH_QUADS, (pose, bufferBuilder) -> {
            // 背景の描画（グレー）
            addQuad(bufferBuilder, pose, -barWidth / 2, 0, barWidth / 2, barHeight, 0x55555555);

            // ヘルスバーの描画（緑）
//            addQuad(bufferBuilder, pose, -barWidth / 2, 0, -barWidth / 2 + healthBarWidth, barHeight, 0x990086C9);
            if (data.legacyVehicle()) {
                addQuad(bufferBuilder, pose, -barWidth / 2, 0, -barWidth / 2 + healthBarWidth, barHeight, 0x990000AA);
            } else {
                addQuad(bufferBuilder, pose, -barWidth / 2, 0, -barWidth / 2 + healthBarWidth, barHeight, 0x99DE0000);
            }
        });

        matrixStack.popPose(); // 状態を元に戻す
    }

    // 四角形を描画するヘルパー関数
    private static void addQuad(VertexConsumer buffer, PoseStack.Pose pose, float minX, float minY, float maxX, float maxY, int color) {
        float a = (color >> 24 & 255) / 255.0F;
        float r = (color >> 16 & 255) / 255.0F;
        float g = (color >> 8 & 255) / 255.0F;
        float b = (color & 255) / 255.0F;

        buffer.addVertex(pose, minX, minY, 0).setColor(r, g, b, a);
        buffer.addVertex(pose, minX, maxY, 0).setColor(r, g, b, a);
        buffer.addVertex(pose, maxX, maxY, 0).setColor(r, g, b, a);
        buffer.addVertex(pose, maxX, minY, 0).setColor(r, g, b, a);
    }

    private static final BlockDisplayContext BLOCK_DISPLAY_CONTEXT = BlockDisplayContext.create();
    private static @Nullable BlockModelResolver blockModelResolver;

    // 26.3 port: BlockRenderDispatcher.renderSingleBlock -> BlockModelResolver + BlockModelRenderState.submit (client guide §8.2)
    public static void renderBlocks(BlockState state, Vector3d offset, Float yaw, PoseStack pose, SubmitNodeCollector collector, int packedLight) {
        if (blockModelResolver == null) {
            blockModelResolver = new BlockModelResolver(Minecraft.getInstance().getModelManager());
        }
        BlockModelRenderState blockState = new BlockModelRenderState();
        blockModelResolver.update(blockState, state, BLOCK_DISPLAY_CONTEXT);

        pose.pushPose();
        pose.translate(offset.x, offset.y, offset.z);

//        pose.translate(4.5, 0, 4.5);
        pose.rotateDegrees(Axis.YP, -yaw);
//        pose.translate(-4.5, 0, -4.5);

        for (int x = -4; x <= 4; x++) {
            for (int y = -4; y <= 4; y++) {
                for (int z = -1; z <= 1; z++) {
                    pose.pushPose();
                    pose.translate(x, y, z);

                    blockState.submit(
                            pose,
                            collector,
                            packedLight, // 明るさ最大
                            OverlayTexture.NO_OVERLAY,
                            EntityRenderState.NO_OUTLINE
                    );

                    pose.popPose();
                }
            }
        }

        pose.popPose();
    }
}
