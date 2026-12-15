package grcmcs.minecraft.mods.pomkotsmechs.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.Pmb99Entity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.legacy.Pmb01Entity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.PomkotsVehicle;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.Pmvc01Entity;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.BasePartsItem;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// PORT-NOTE(26.3): LivingEntityRenderer.render(entity, ...) is split into extractRenderState (has the entity) and submit
// (has the PoseStack). The seat offset is computed at extract time and applied at the start of submit, which leaks into the
// flame/shadow the dispatcher draws afterwards exactly like the old HEAD translate did.
@Mixin(LivingEntityRenderer.class)
public abstract class BotDriverRenderer <T extends LivingEntity, S extends LivingEntityRenderState, M extends EntityModel<? super S>> {
    private static final Logger LOGGER = LoggerFactory.getLogger(PomkotsMechs.MODID);

    @Unique
    private static final RenderStateDataKey<Vec3> SEAT_OFFSET = RenderStateDataKey.create(() -> "pomkotsmechs:seat_offset");

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
    public void onExtractRenderState(T entity, S state, float tickDelta, CallbackInfo ci) {
        Vec3 offset = null;
        // エンティティが特定のエンティティに乗っている場合、座標を調整する
        if (entity.getVehicle() instanceof PomkotsVehicle robot) {
            Vec3 seatPos = robot instanceof Pmvc01Entity pmvc
                    ? pmvc.getClientSeatPosForRender(entity, tickDelta)
                    : robot.getClientSeatPos(entity);
            offset = Vec3.ZERO;

            //@JOKE
            if (robot instanceof Pmvc01Entity pmvc && pmvc.getVehicle() instanceof Pmb99Entity pmb99) {
                offset = offset.add(seatPos.x() + pmb99.seatPos.x, seatPos.y() + pmb99.seatPos.y, seatPos.z() + pmb99.seatPos.z());
            }

            // エンティティの位置を座席位置に変更
            if (robot instanceof Pmvc01Entity pmvc && pmvc.getHeadParts().getItem() instanceof BasePartsItem.Head h && h.isFullCovered()) {
                offset = offset.add(seatPos.x(), seatPos.y() - 1, seatPos.z());
            } else {
                offset = offset.add(seatPos.x(), seatPos.y(), seatPos.z());
            }
        } else if (entity.getVehicle() instanceof Pmb01Entity robot) {
            Vec3 seatPos = robot.getClientSeatPos();

            // エンティティの位置を座席位置に変更
            offset = new Vec3(seatPos.x(), seatPos.y(), seatPos.z());
        }
        state.setData(SEAT_OFFSET, offset);
    }

    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", at = @At("HEAD"))
    public void onSubmit(S state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera, CallbackInfo ci) {
        Vec3 offset = state.getData(SEAT_OFFSET);
        if (offset != null) {
            poseStack.translate(offset.x, offset.y, offset.z);
        }
    }
}
