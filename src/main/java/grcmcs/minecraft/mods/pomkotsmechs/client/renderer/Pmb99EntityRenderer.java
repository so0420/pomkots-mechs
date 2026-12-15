package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.Bones;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.Pmb99EntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.Pmb07Entity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.Pmb99Entity;
import java.util.function.Consumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class Pmb99EntityRenderer extends PomkotsGeoEntityRenderer<Pmb99Entity, LivingEntityRenderState> {
    /**
     * PORT-NOTE(26.3): seat write-back (animatable.seatPos / seatRots[0]), captured during extraction; null when nobody
     * controls the entity.
     */
    private record SeatSink(Consumer<Vec3> seatPos, Consumer<Float> seatPitch, double passengersRidingOffset) {}

    private static final DataTicket<SeatSink> SEAT_SINK = DataTicket.create("pomkotsmechs_pmb99_seat_sink", SeatSink.class);

    public Pmb99EntityRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new Pmb99EntityModel());
        // PORT-NOTE(26.3): 4.x assigned this constant scale in preApplyRenderLayers every frame.
        withScale(Pmb07Entity.DEFAULT_SCALE, Pmb07Entity.DEFAULT_SCALE);
    }

    @Override
    public void addRenderData(Pmb99Entity animatable, Void relatedObject, LivingEntityRenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        if (animatable.getControllingPassenger() != null) {
            renderState.addGeckolibData(SEAT_SINK, new SeatSink(
                    pos -> animatable.seatPos = pos,
                    pitch -> animatable.seatRots[0] = pitch,
                    animatable.getPassengersRidingOffset()));
        }
        RenderUtils.putBars(renderState, RenderUtils.captureBossBars(animatable, 7));
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
        SeatSink seatSink = renderPassInfo.getGeckolibData(SEAT_SINK);
        if (seatSink != null) {
            seatSink.seatPitch().accept(getSeatPitch(snapshots));
        }
    }

    @Override
    public void adjustRenderPose(RenderPassInfo<LivingEntityRenderState> renderPassInfo) {
        super.adjustRenderPose(renderPassInfo);
        SeatSink seatSink = renderPassInfo.getGeckolibData(SEAT_SINK);
        if (seatSink != null) {
            // PORT-NOTE(26.3): 4.x read getLocalPosition() after super.actuallyRender; the same positions now come from
            // bone position listeners while the model is drawn.
            Vec3[] seatAndRoot = new Vec3[2];
            renderPassInfo.addBonePositionListener("seet", (worldPos, modelPos, localPos) -> {
                seatAndRoot[0] = localPos;
                publishSeatPosition(seatAndRoot, seatSink);
            });
            renderPassInfo.addBonePositionListener("root", (worldPos, modelPos, localPos) -> {
                seatAndRoot[1] = localPos;
                publishSeatPosition(seatAndRoot, seatSink);
            });
        }
    }

    private static void publishSeatPosition(Vec3[] seatAndRoot, SeatSink seatSink) {
        if (seatAndRoot[0] != null && seatAndRoot[1] != null) {
            seatSink.seatPos().accept(getSeatPosition(seatAndRoot[0], seatAndRoot[1], seatSink.passengersRidingOffset()));
        }
    }

    private static Vec3 getSeatPosition(Vec3 seatPos, Vec3 rootPos, double passengersRidingOffset) {
        return new Vec3(
                seatPos.x * 1 - rootPos.x * 1,
                seatPos.y * 1 - rootPos.y * 1 - passengersRidingOffset,
                seatPos.z * 1 - rootPos.z * 1);
    }

    private static float getSeatPitch(BoneSnapshots snapshots) {
        BoneSnapshot vcSeat = snapshots.get("seet").orElse(null);
        if (vcSeat != null) {
            return Bones.getRotX(vcSeat);
        } else {
            return 0;
        }
    }

    // PORT-NOTE(26.3): the unused private seatInfo(model, animatable) helper (world position of "seet") was not ported.

    @Override
    public void postRenderPass(RenderPassInfo<LivingEntityRenderState> renderPassInfo, SubmitNodeCollector renderTasks) {
        super.postRenderPass(renderPassInfo, renderTasks);
        RenderUtils.submitBars(renderPassInfo, renderTasks);
    }

    // PORT-NOTE(26.3): Entity#getBoundingBoxForCulling() is now a renderer hook; the boss keeps its own box.
    @Override
    protected AABB getBoundingBoxForCulling(Pmb99Entity entity, float partialTick) {
        return entity.getBoundingBoxForCulling();
    }
}
