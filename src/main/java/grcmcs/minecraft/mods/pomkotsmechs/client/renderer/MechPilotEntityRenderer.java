package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.MechPilotEntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.PomkotsCustomAnimations;
import grcmcs.minecraft.mods.pomkotsmechs.entity.npc.pilot.MechPilotEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.PomkotsVehicle;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.Pmvc01Entity;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.BasePartsItem;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.phys.Vec3;

public class MechPilotEntityRenderer extends PomkotsGeoEntityRenderer<MechPilotEntity, LivingEntityRenderState> {
    /** PORT-NOTE(26.3): seat offset of the ridden PomkotsVehicle, captured during extraction (absent when not riding one). */
    private static final DataTicket<Vec3> SEAT_POS = DataTicket.create("pomkotsmechs_mech_pilot_seat_pos", Vec3.class);

    public MechPilotEntityRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new MechPilotEntityModel());
    }

    @Override
    public void addRenderData(MechPilotEntity animatable, Void relatedObject, LivingEntityRenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        if (animatable.getVehicle() instanceof PomkotsVehicle robot) {
            Vec3 seatPos = robot instanceof Pmvc01Entity pmvc
                    ? pmvc.getClientSeatPosForRender(animatable, partialTick)
                    : robot.getClientSeatPos(animatable);

            // エンティティの位置を座席位置に変更
            if (robot instanceof Pmvc01Entity pmvc && pmvc.getHeadParts().getItem() instanceof BasePartsItem.Head h && h.isFullCovered()) {
                renderState.addGeckolibData(SEAT_POS, new Vec3(seatPos.x(), seatPos.y() - 1, seatPos.z()));
            } else {
                renderState.addGeckolibData(SEAT_POS, new Vec3(seatPos.x(), seatPos.y(), seatPos.z()));
            }
        }
    }

    @Override
    public void adjustRenderPose(RenderPassInfo<LivingEntityRenderState> renderPassInfo) {
        // PORT-NOTE(26.3): 4.x translated before super.actuallyRender, i.e. before the entity rotations.
        Vec3 seatPos = renderPassInfo.getGeckolibData(SEAT_POS);
        if (seatPos != null) {
            renderPassInfo.poseStack().translate(seatPos.x(), seatPos.y(), seatPos.z());
        }

        super.adjustRenderPose(renderPassInfo);
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
        PomkotsCustomAnimations.apply(getGeoModel(), renderPassInfo, snapshots);
    }
}
