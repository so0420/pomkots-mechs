package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.PlayerDummyEntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.PlayerDummyEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class PlayerDummyEntityRenderer extends PomkotsGeoEntityRenderer<PlayerDummyEntity, LivingEntityRenderState> {
    public PlayerDummyEntityRenderer(EntityRendererProvider.Context renderManager) {
        super(renderManager, new PlayerDummyEntityModel());
        // PORT-NOTE(26.3): 4.x assigned this constant scale in preApplyRenderLayers every frame.
        withScale(PlayerDummyEntity.DEFAULT_SCALE, PlayerDummyEntity.DEFAULT_SCALE);
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
//        if (animatable.getVehicle() != null) {
//            BakedGeoModel vehicleModel = ((ProtoBotEntity) (animatable.getVehicle())).getBakedGeoModel();
//
//            if (vehicleModel != null) {
//                GeoBone dmRoot = model.getBone("hip").get();
//                GeoBone vcSeat = vehicleModel.getBone("head").get();
//
//                Vector3d seatPos = vcSeat.getModelPosition();
//                Vector3d headPos = dmRoot.getModelPosition();
//
//                dmRoot.setPosX((float) seatPos.x * ProtoBotEntity.DEFAULT_SCALE - (float) headPos.x);
//                dmRoot.setPosY((float) seatPos.y * ProtoBotEntity.DEFAULT_SCALE - (float) headPos.y);
//                dmRoot.setPosZ((float) seatPos.z * ProtoBotEntity.DEFAULT_SCALE - (float) headPos.z);
//            }
//        }
    }
}
