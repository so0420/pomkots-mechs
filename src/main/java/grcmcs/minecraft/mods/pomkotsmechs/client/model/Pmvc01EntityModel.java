package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.Bones;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.PomkotsGeoTickets;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.Pmvc01Entity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.equipment.action.custom.Motion;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

public class Pmvc01EntityModel extends GeoModel<Pmvc01Entity> implements PomkotsCustomAnimations {
    public static float SHOULDER_AIM_PITCH_CALIBRATION_DEGREES = -15F;

    /** 26.3 port: the per-slot entity values setCustomAnimations read, captured at extraction. */
    public record SlotAim(float visualWeaponAimPitch, boolean inAction, boolean armPitchAimingEnabled,
                          boolean shoulderPitchAimingEnabled, boolean grenadeMotion) {
        static SlotAim capture(Pmvc01Entity animatable, int inventorySlot, boolean flightMode, Pmvc01Entity.CameraTarget cameraTarget) {
            boolean inAction = animatable.isWeaponSlotInAction(inventorySlot);
            boolean armPitchAimingEnabled = animatable.isWeaponSlotArmPitchAimingEnabled(inventorySlot);
            boolean shoulderPitchAimingEnabled = animatable.isWeaponSlotShoulderPitchAimingEnabled(inventorySlot);
            // The pitch can need a long ray cast; skip it when applyArmAimPitch/applyShoulderAimPitch will not use it.
            boolean pitchUsed = !flightMode && inAction && (armPitchAimingEnabled || shoulderPitchAimingEnabled);
            return new SlotAim(pitchUsed ? animatable.getVisualWeaponAimPitch(inventorySlot, cameraTarget) : 0F,
                    inAction,
                    armPitchAimingEnabled,
                    shoulderPitchAimingEnabled,
                    animatable.getWeaponSlotMotion(inventorySlot) == Motion.GRENADE);
        }
    }

    public record AimData(boolean flightMode, SlotAim rightHand, SlotAim leftHand, SlotAim rightShoulder, SlotAim leftShoulder) {
    }

    private static final DataTicket<AimData> AIM = DataTicket.create("pomkotsmechs_pmvc01_aim", AimData.class);

    @Override
    public void addAdditionalStateData(Pmvc01Entity animatable, @Nullable Object relatedObject, GeoRenderState renderState) {
        // 26.3 port: entity state is only available at extraction (GeckoLib 5)
        renderState.addGeckolibData(PomkotsGeoTickets.TEXTURE, chooseTexture(animatable));
        boolean flightMode = animatable.isFlightMode();
        Pmvc01Entity.CameraTarget cameraTarget = new Pmvc01Entity.CameraTarget();
        renderState.addGeckolibData(AIM, new AimData(flightMode,
                SlotAim.capture(animatable, Pmvc01Entity.INV_WEAPON_RIGHT_HAND, flightMode, cameraTarget),
                SlotAim.capture(animatable, Pmvc01Entity.INV_WEAPON_LEFT_HAND, flightMode, cameraTarget),
                SlotAim.capture(animatable, Pmvc01Entity.INV_WEAPON_RIGHT_SHOULDER, flightMode, cameraTarget),
                SlotAim.capture(animatable, Pmvc01Entity.INV_WEAPON_LEFT_SHOULDER, flightMode, cameraTarget)));
    }

    @Override
    public void setCustomAnimations(RenderPassInfo<?> renderPassInfo, BoneSnapshots snapshots) {
        AimData aim = renderPassInfo.getGeckolibData(AIM);
        if (aim == null) return;

        applyArmAimPitch(snapshots, aim, aim.rightHand(),
                "right_shoulder");
        applyArmAimPitch(snapshots, aim, aim.leftHand(),
                "left_shoulder");
        applyShoulderAimPitch(snapshots, aim, aim.rightShoulder(),
                "right_shoulder_hunger_rotate", "weapon_right_shoulder");
        applyShoulderAimPitch(snapshots, aim, aim.leftShoulder(),
                "left_shoulder_hunger_rotate", "weapon_left_shoulder");
    }

    private void applyAimPitch(BoneSnapshots snapshots, String boneName, float pitch, boolean active) {
        if (!active) return;
        BoneSnapshot bone = snapshots.get(boneName).orElse(null);
        // This hook can run more than once per frame (for example Iris shadow
        // passes), so adding to the current rotation would accumulate forever.
        // Weapon animations use a forward-facing baseline while firing.
        // 26.3 port: GeckoLib 4.4.9 setRotX was absolute (rest rotation included), so Bones.setRotX keeps the shipped behaviour.
        if (bone != null) Bones.setRotX(bone, pitch);
    }

    private void applyArmAimPitch(BoneSnapshots snapshots, AimData aim, SlotAim slot,
                                  String boneName) {
        // FLIGHT rotates the entire mech to its aiming pitch. Applying the
        // per-weapon correction as well would rotate the arm a second time and
        // fight the flight-pose animation authored in Blockbench.
        if (aim.flightMode()) return;
        float pitch = -slot.visualWeaponAimPitch() * Mth.DEG_TO_RAD;
        applyAimPitch(snapshots, boneName, pitch,
                slot.inAction()
                        && slot.armPitchAimingEnabled());
    }

    private void applyShoulderAimPitch(BoneSnapshots snapshots, AimData aim, SlotAim slot,
                                       String hangerBoneName, String weaponBoneName) {
        // In FLIGHT mode the full model already follows the firing pitch and
        // the shoulder stow angle is restored by the flight animation itself.
        // Do not add the normal-mode shoulder calibration/aim pitch on top.
        if (aim.flightMode()) return;
        if (!slot.inAction()) return;
        if (!slot.shoulderPitchAimingEnabled()) return;
        float pitch = -slot.visualWeaponAimPitch() * Mth.DEG_TO_RAD;

        // The grenade animation deliberately spins the hanger to 250 degrees.
        // Preserve that animation and apply aiming at its child instead.
        String targetBoneName = slot.grenadeMotion()
                ? weaponBoneName
                : hangerBoneName;
        BoneSnapshot bone = snapshots.get(targetBoneName).orElse(null);
        if (bone != null) {
            // The 20-degree bind-pose rotation from the geo model is already
            // applied separately by GeckoLib. setRotX is the animation delta.
            // 26.3 port: in GeckoLib 4.4.9 setRotX was in fact absolute; Bones.setRotX reproduces that.
            float calibratedPitch = SHOULDER_AIM_PITCH_CALIBRATION_DEGREES * Mth.DEG_TO_RAD;
            Bones.setRotX(bone, calibratedPitch + pitch);
        }
    }

    @Override
    public Identifier getAnimationResource(Pmvc01Entity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "pmvc01");
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "pmvc01");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return renderState.getGeckolibData(PomkotsGeoTickets.TEXTURE);
    }

    private Identifier chooseTexture(Pmvc01Entity animatable) {
        if (animatable.canWork(false) && !animatable.isBroken()) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/pmvc01.png");
        } else {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/pmvc01stop.png");
        }
    }
}
