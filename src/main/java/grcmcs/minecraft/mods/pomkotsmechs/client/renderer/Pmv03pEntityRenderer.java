package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.Bones;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.Pmv03pEntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.Pmv03pEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Pmv03pEntityRenderer extends PomkotsGeoEntityRenderer<Pmv03pEntity, LivingEntityRenderState> {
    private static final Logger LOGGER = LoggerFactory.getLogger(PomkotsMechs.MODID);

    /** PORT-NOTE(26.3): seat write-back target (setClientSeatPos/1/2), captured during extraction. */
    private interface SeatSink {
        void accept(Vec3 p1, Vec3 p2);
    }

    /** PORT-NOTE(26.3): entity values the 4.x renderer read while rendering, captured during extraction. */
    private record Visuals(float xrot, @Nullable SeatSink seatSink, RenderUtils.@Nullable BarData hud) {}

    private static final DataTicket<Visuals> VISUALS = DataTicket.create("pomkotsmechs_pmv03p_visuals", Visuals.class);

    public Pmv03pEntityRenderer(EntityRendererProvider.Context renderManager) {
        this(renderManager, new Pmv03pEntityModel());
    }

    public Pmv03pEntityRenderer(EntityRendererProvider.Context renderManager, Pmv03pEntityModel model) {
        super(renderManager, model);
        // PORT-NOTE(26.3): 4.x assigned this constant scale in preApplyRenderLayers every frame.
        withScale(Pmv03pEntity.DEFAULT_SCALE, Pmv03pEntity.DEFAULT_SCALE);
        withRenderLayer(new PomkotsGlowingGeoLayer<>(this)); // FIX(26.3): 4.x glowmask preprocessing
    }

    @Override
    public void addRenderData(Pmv03pEntity animatable, Void relatedObject, LivingEntityRenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        float xrot = this.interpolateAngle(partialTick, animatable.xRotO, animatable.getXRot());
        SeatSink seatSink = null;
        if (animatable.getDrivingPassenger() != null) {
            seatSink = (p1, p2) -> {
                animatable.setClientSeatPos(p1);
                animatable.setClientSeatPos1(p1);
                animatable.setClientSeatPos2(p2);
            };
        }
        renderState.addGeckolibData(VISUALS, new Visuals(xrot, seatSink, RenderUtils.captureAdditionalHud(animatable)));
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
        Visuals d = renderPassInfo.getGeckolibData(VISUALS);
        if (d == null) return;
        // PORT-NOTE(26.3): 4.x wrote the rotation before the animations ran, so a keyframed rotation replaced it.
        BoneSnapshot body = snapshots.get("body").get();
        if (!body.hasRotation()) {
            Bones.setRotX(body, (float)Math.toRadians(-d.xrot()));
        }
    }

    @Override
    public void adjustRenderPose(RenderPassInfo<LivingEntityRenderState> renderPassInfo) {
        super.adjustRenderPose(renderPassInfo);
        Visuals d = renderPassInfo.getGeckolibData(VISUALS);
        if (d == null || d.seatSink() == null) return;
        // PORT-NOTE(26.3): 4.x read getLocalPosition() after super.actuallyRender; the same positions now come from
        // bone position listeners while the model is drawn.
        Vec3[] positions = new Vec3[3];
        renderPassInfo.addBonePositionListener("seat1", (worldPos, modelPos, localPos) -> {
            positions[0] = localPos;
            publishSeatPositions(positions, d.seatSink());
        });
        renderPassInfo.addBonePositionListener("seat2", (worldPos, modelPos, localPos) -> {
            positions[1] = localPos;
            publishSeatPositions(positions, d.seatSink());
        });
        renderPassInfo.addBonePositionListener("trot", (worldPos, modelPos, localPos) -> {
            positions[2] = localPos;
            publishSeatPositions(positions, d.seatSink());
        });
    }

    private static void publishSeatPositions(Vec3[] positions, SeatSink seatSink) {
        if (positions[0] != null && positions[1] != null && positions[2] != null) {
            var p1 = getSeatPosition(positions[0], positions[2]);
            var p2 = getSeatPosition(positions[1], positions[2]);
            seatSink.accept(p1, p2);
        }
    }

    private float interpolateAngle(float partialTicks, float prevAngle, float currentAngle) {
        float wrappedPrev = Mth.wrapDegrees(prevAngle);
        float wrappedCurrent = Mth.wrapDegrees(currentAngle);

        // 補間の途中でジャンプが起きないように調整
        float delta = wrappedCurrent - wrappedPrev;
        if (delta < -180.0F) delta += 360.0F;
        if (delta > 180.0F) delta -= 360.0F;

        return Mth.wrapDegrees(wrappedPrev + partialTicks * delta);
    }

    private static Vec3 getSeatPosition(Vec3 seatPos, Vec3 rootPos) {
        return new Vec3(
                seatPos.x * Pmv03pEntity.DEFAULT_SCALE - rootPos.x * Pmv03pEntity.DEFAULT_SCALE,
                seatPos.y * Pmv03pEntity.DEFAULT_SCALE - rootPos.y * Pmv03pEntity.DEFAULT_SCALE - 2.8F,
                seatPos.z * Pmv03pEntity.DEFAULT_SCALE - rootPos.z * Pmv03pEntity.DEFAULT_SCALE);
    }

    @Override
    public void postRenderPass(RenderPassInfo<LivingEntityRenderState> renderPassInfo, SubmitNodeCollector renderTasks) {
        super.postRenderPass(renderPassInfo, renderTasks);
        // PORT-NOTE(26.3): 4.x drew this HUD at the end of actuallyRender (model scale applied), and the
        // AutoGlowingGeoLayer re-render ran actuallyRender a second time, so the HUD was drawn twice; both draws are kept.
        RenderUtils.submitBarsScaled(renderPassInfo, renderTasks, Pmv03pEntity.DEFAULT_SCALE, Pmv03pEntity.DEFAULT_SCALE);
        RenderUtils.submitBarsScaled(renderPassInfo, renderTasks, Pmv03pEntity.DEFAULT_SCALE, Pmv03pEntity.DEFAULT_SCALE);
    }

    // PORT-NOTE(26.3): Entity.noCulling was removed; this vehicle was never culled in 1.20.1.
    @Override
    protected boolean affectedByCulling(Pmv03pEntity entity) {
        return false;
    }
}
