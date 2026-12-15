package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.Pmb01EntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.PomkotsCustomAnimations;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.legacy.Pmb01Entity;
import java.util.function.Consumer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.phys.Vec3;

public class Pmb01EntityRenderer extends PomkotsGeoEntityRenderer<Pmb01Entity, LivingEntityRenderState> {
    /** PORT-NOTE(26.3): seat write-back target, captured during extraction (null when nobody controls the entity). */
    private static final DataTicket<SeatSink> SEAT_SINK = DataTicket.create("pomkotsmechs_pmb01_seat_sink", SeatSink.class);

    private interface SeatSink extends Consumer<Vec3> {}

    public Pmb01EntityRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new Pmb01EntityModel());
        // PORT-NOTE(26.3): 4.x assigned this constant scale in preApplyRenderLayers every frame.
        withScale(Pmb01Entity.DEFAULT_SCALE, Pmb01Entity.DEFAULT_SCALE);
    }

    @Override
    public void addRenderData(Pmb01Entity animatable, Void relatedObject, LivingEntityRenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        if (animatable.getControllingPassenger() != null) {
            renderState.addGeckolibData(SEAT_SINK, animatable::setClientSeatPos);
        }
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
        PomkotsCustomAnimations.apply(getGeoModel(), renderPassInfo, snapshots);
    }

    @Override
    public void adjustRenderPose(RenderPassInfo<LivingEntityRenderState> renderPassInfo) {
        super.adjustRenderPose(renderPassInfo);
//        RenderUtils.renderAdditionalHud(poseStack, animatable, this.entityRenderDispatcher.cameraOrientation(), bufferSource);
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
            seatSink.accept(getSeatPosition(seatAndRoot[0], seatAndRoot[1]));
        }
    }

    private static Vec3 getSeatPosition(Vec3 seatPos, Vec3 rootPos) {
        return new Vec3(
                seatPos.x * Pmb01Entity.DEFAULT_SCALE - rootPos.x * Pmb01Entity.DEFAULT_SCALE,
                seatPos.y * Pmb01Entity.DEFAULT_SCALE - rootPos.y * Pmb01Entity.DEFAULT_SCALE - 19F,
                seatPos.z * Pmb01Entity.DEFAULT_SCALE - rootPos.z * Pmb01Entity.DEFAULT_SCALE);
    }
}
