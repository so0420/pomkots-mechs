package grcmcs.minecraft.mods.pomkotsmechs.mixin;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.Pmv03EntityRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.client.misc.ClientScreenShake;
import grcmcs.minecraft.mods.pomkotsmechs.client.misc.ClientCutsceneCamera;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.Pmv03Entity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.Pmvc01Entity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.flight.FlightControlType;
import grcmcs.minecraft.mods.pomkotsmechs.cutscene.CutsceneCameraEntity;
import grcmcs.minecraft.mods.pomkotsmechs.misc.arena.core.ArenaCameraEntity;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@Mixin(value = Camera.class, priority = 100)
public abstract class CameraMixin {
    @Shadow
    protected abstract void setPosition(Vec3 vec3);

    @Shadow
    private @Nullable Entity entity;

    @Shadow
    private boolean detached;

    @Shadow
    @Final
    private Minecraft minecraft;

    // PORT-NOTE(26.3): Camera.setup(BlockGetter, Entity, thirdPerson, inverse, partialTick) is gone; alignWithEntity is the
    // same body (called from Camera.update before the FOV and cull frustum are computed). The old arguments are read from
    // the camera: entity, detached (= !firstPerson) and the mirrored camera type.
    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void adjustCameraPosition(float partialTick, CallbackInfo ci) {
        Entity viewEntity = this.entity;
        boolean thirdPerson = this.detached;
        boolean inverse = this.minecraft.options.getCameraType().isMirrored();
        if (viewEntity instanceof CutsceneCameraEntity cutsceneCamera) {
            Camera camera = (Camera) (Object) this;
            if (cutsceneCamera.usesDirectApproachView()) {
                ClientCutsceneCamera.Rotation target =
                        pomkotsmechs$rotationTo(
                                camera, cutsceneCamera.getClientLookTarget(partialTick));
                ClientCutsceneCamera.Rotation rotation =
                        ClientCutsceneCamera.blendDirectApproachRotation(
                                cutsceneCamera.getId(),
                                target.yaw(), target.pitch(),
                                cutsceneCamera.getDirectRotationTicks(), partialTick);
                ((CameraAccessor) camera).invokeSetRotation(rotation.yaw(), rotation.pitch());
            } else if (cutsceneCamera.usesFixedView()) {
                ClientCutsceneCamera.Rotation rotation =
                        ClientCutsceneCamera.blendInitialRotation(
                                cutsceneCamera.getFixedViewYaw(partialTick),
                                cutsceneCamera.getFixedViewPitch(partialTick),
                                partialTick);
                ((CameraAccessor) camera).invokeSetRotation(
                        rotation.yaw(), rotation.pitch());
            } else {
                pomkotsmechs$lookAt(camera, cutsceneCamera.getClientLookTarget(partialTick));
            }
            return;
        }

        if (viewEntity instanceof ArenaCameraEntity arenaCamera) {
            Camera camera = (Camera) (Object) this;
            pomkotsmechs$lookAt(camera, arenaCamera.getClientLookTarget(partialTick));
            return;
        }

        if (viewEntity instanceof Player player) {
            Camera camera = (Camera) (Object) this;
            // プレイヤーが巨大ロボに乗っているかを判定
            if (player.getVehicle() instanceof Pmvc01Entity pmg && !thirdPerson) {
                Vec3 bonePos = pmg.getMainCameraPosition();
                if (pmg.isFlightMode() && pomkotsmechs$usesFreeFlightCamera()) {
					bonePos = grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.flight.FlightOrientation
							.rotate(pmg.getFlightOrientation(), bonePos);
				}

                // カメラ位置をボーン位置に設定
                setPosition(pmg.getPosition(partialTick).add(bonePos));

            } else if (player.getVehicle() instanceof Pmv03Entity pmg && !thirdPerson) {
                Vec3 bonePos = pmg.getMainCameraPosition();

                // カメラ位置をボーン位置に設定
                setPosition(pmg.getPosition(partialTick).add(bonePos));
            }

            if (player.getVehicle() instanceof Pmvc01Entity pmg && pmg.isFlightMode()
                    && pomkotsmechs$usesFreeFlightCamera()) {
				if (thirdPerson) {
					Quaternionf orientation = pmg.getFlightOrientation();
					Vec3 forward = grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.flight.FlightOrientation.forward(orientation);
					Vec3 up = grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.flight.FlightOrientation.up(orientation);
					double sign = inverse ? 1.0D : -1.0D;
					setPosition(pmg.getPosition(partialTick)
							.add(up.scale(4.0D)).add(forward.scale(14.0D * sign)));
				}
                pomkotsmechs$applyFlightRotation(camera, pmg.getFlightOrientation());
            }
            ClientCutsceneCamera.rememberRenderedRotation(
                    camera.yRot(), camera.xRot());
        }

        if (thirdPerson) return;

        ClientScreenShake.Sample shake = ClientScreenShake.sample(partialTick);
        if (shake.active()) {
            Camera camera = (Camera) (Object) this;
            setPosition(camera.position().add(shake.position()));
            ((CameraAccessor) camera).invokeSetRotation(
                    camera.yRot() + shake.yaw(),
                    camera.xRot() + shake.pitch());
        }
    }

    private static void pomkotsmechs$applyFlightRotation(Camera camera, Quaternionf orientation) {
        CameraAccessor accessor = (CameraAccessor)camera;
        // 1.20.1-convention camera rotation (forwards +Z, left +X)
        Quaternionf legacyRotation = new Quaternionf(orientation).normalize();
        // PORT-NOTE(26.3): Camera.rotation now uses rotationYXZ(PI - yaw, -pitch, 0) with forwards -Z / left -X, i.e. the
        // 1.20.1 rotation times rotY(180deg). Store it in that convention; the world-space vectors stay identical.
        accessor.pomkotsmechs$getRotation().set(legacyRotation).rotateY((float) Math.PI);
        accessor.pomkotsmechs$getForwards().set(0.0F, 0.0F, 1.0F).rotate(legacyRotation);
        accessor.pomkotsmechs$getUp().set(0.0F, 1.0F, 0.0F).rotate(legacyRotation);
        accessor.pomkotsmechs$getLeft().set(1.0F, 0.0F, 0.0F).rotate(legacyRotation);
        accessor.setYRot(grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.flight.FlightOrientation.yawDegrees(legacyRotation));
        accessor.setXRot(grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.flight.FlightOrientation.pitchDegrees(legacyRotation));
        accessor.pomkotsmechs$setDirty(accessor.pomkotsmechs$getDirty() | 3);
    }

    private static boolean pomkotsmechs$usesFreeFlightCamera() {
        return FlightControlType.fromName(PomkotsMechs.CONFIG.flightControlType)
                == FlightControlType.SIMPLE_FLIGHT_SIM;
    }

    private static void pomkotsmechs$lookAt(Camera camera, Vec3 target) {
        ClientCutsceneCamera.Rotation rotation = pomkotsmechs$rotationTo(camera, target);
        ((CameraAccessor) camera).invokeSetRotation(rotation.yaw(), rotation.pitch());
    }

    private static ClientCutsceneCamera.Rotation pomkotsmechs$rotationTo(Camera camera, Vec3 target) {
        Vec3 position = camera.position();
        double dx = target.x - position.x;
        double dy = target.y - position.y;
        double dz = target.z - position.z;
        double horizontalDistance = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) (-(Mth.atan2(dy, horizontalDistance) * Mth.RAD_TO_DEG));
        return new ClientCutsceneCamera.Rotation(yaw, pitch);
    }
}
