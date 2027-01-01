package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.PerBoneRender;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.geckolib.util.RenderUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.MechPartsSwap;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.Pmvc01Entity;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.BasePartsItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.extension.BuilderUnitItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.extension.GliderUnitItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.extension.HoverUnitItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.extension.SBUnitProtoTypeItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.TenpouItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * PORT-NOTE(26.3): GeckoLib 5 split of the 4.x renderForBone layer (guide geckolib.md §7.2).
 * The attached item stacks are turned into ItemStackRenderStates during extraction (with the same static item context
 * the 4.x code set around renderStatic), and drawn from per-bone render tasks with the 4.x bone pose.
 */
public class Pmvc01EntityPartsLayer <T extends Pmvc01Entity> extends GeoRenderLayer<T, Void, LivingEntityRenderState> {
    private static final DataTicket<PartsData> PARTS = DataTicket.create("pomkotsmechs_pmvc01_parts", PartsData.class);

    /** One weapon attached to a bone, with everything renderWeapon decided from the entity. */
    private record WeaponPart(ItemStackRenderState item, BasePartsItem.AttachSide side, boolean flightShoulder,
                              BasePartsItem.WeaponInterface.@Nullable ShoulderStowTransform stowTransform,
                              BasePartsItem.WeaponInterface.@Nullable FlightRenderTransform flightTransform,
                              boolean tenpouFlip, Away away, int inventorySlot,
                              BasePartsItem.WeaponInterface.@Nullable MeleeTrail trail) {}

    /** Offset in blocks along the world axes and size of a part that is being swapped. */
    private record Away(Vector3f offset, float scale) {
        static final Away NONE = new Away(new Vector3f(), 1);

        /** @param side -1 right, 1 left, 0 back */
        static Away of(Pmvc01Entity mech, float away, int side) {
            if (away <= 0) return NONE;
            Vec3 direction = side == 0 ? new Vec3(0, 0.3, -3.2) : new Vec3(3.2 * side, 0.4, 0);
            return new Away(direction.scale(away).yRot(-mech.yBodyRot * Mth.DEG_TO_RAD).toVector3f(), Pmvc01EntityRenderer.awayScale(away));
        }

        void apply(PoseStack poseStack, RenderPassInfo<?> renderPassInfo) {
            if (this == NONE) return;
            poseStack.last().pose().translateLocal(renderPassInfo.getPreRenderMatrixState().transformDirection(new Vector3f(offset)));
            poseStack.scale(scale, scale, scale);
        }
    }

    private record ExtensionPart(ItemStackRenderState item, Away away) {}

    private record PartsData(@Nullable WeaponPart rightHand, @Nullable WeaponPart rightArm,
                             @Nullable WeaponPart leftHand, @Nullable WeaponPart leftArm,
                             @Nullable WeaponPart rightShoulder, @Nullable WeaponPart leftShoulder,
                             List<ExtensionPart> spine, List<ExtensionPart> backpack) {}

    public Pmvc01EntityPartsLayer(GeoRenderer<T, Void, LivingEntityRenderState> entityRendererIn) {
        super(entityRendererIn);
    }

    @Override
    public void addRenderData(T animatable, @Nullable Void relatedObject, LivingEntityRenderState renderState, float partialTick) {
        renderState.addGeckolibData(PARTS, new PartsData(
                this.extractWeapon(BasePartsItem.AttachSide.RIGHT, BasePartsItem.WeaponInterface.WeaponAttachPoint.ATTACH_POINT_HAND, MechPartsSwap.RIGHT_ARM_WEAPON, animatable, partialTick),
                this.extractWeapon(BasePartsItem.AttachSide.RIGHT, BasePartsItem.WeaponInterface.WeaponAttachPoint.ATTACH_POINT_ARM, MechPartsSwap.RIGHT_ARM_WEAPON, animatable, partialTick),
                this.extractWeapon(BasePartsItem.AttachSide.LEFT, BasePartsItem.WeaponInterface.WeaponAttachPoint.ATTACH_POINT_HAND, MechPartsSwap.LEFT_ARM_WEAPON, animatable, partialTick),
                this.extractWeapon(BasePartsItem.AttachSide.LEFT, BasePartsItem.WeaponInterface.WeaponAttachPoint.ATTACH_POINT_ARM, MechPartsSwap.LEFT_ARM_WEAPON, animatable, partialTick),
                this.extractWeapon(BasePartsItem.AttachSide.RIGHT, BasePartsItem.WeaponInterface.WeaponAttachPoint.ATTACH_POINT_SHOULDER, MechPartsSwap.RIGHT_SHOULDER_WEAPON, animatable, partialTick),
                this.extractWeapon(BasePartsItem.AttachSide.LEFT, BasePartsItem.WeaponInterface.WeaponAttachPoint.ATTACH_POINT_SHOULDER, MechPartsSwap.LEFT_SHOULDER_WEAPON, animatable, partialTick),
                this.extractExtensionsSpine(animatable, partialTick),
                this.extractExtensionsBackpack(animatable, partialTick)));
    }

    @Override
    public void addPerBoneRender(RenderPassInfo<LivingEntityRenderState> renderPassInfo, BiConsumer<GeoBone, PerBoneRender<LivingEntityRenderState>> consumer) {
        PartsData parts = renderPassInfo.getGeckolibData(PARTS);
        Pmvc01FlightTrailRenderer.Frame trailFrame = renderPassInfo.getGeckolibData(Pmvc01FlightTrailRenderer.FRAME);

        for (GeoBone bone : renderPassInfo.model().topLevelBones()) {
            this.addPerBoneRender(bone, parts, trailFrame, consumer);
        }
    }

    private void addPerBoneRender(GeoBone bone, @Nullable PartsData parts, Pmvc01FlightTrailRenderer.@Nullable Frame trailFrame, BiConsumer<GeoBone, PerBoneRender<LivingEntityRenderState>> consumer) {
        String name = bone.name();
        if (trailFrame != null && name.startsWith("flight_trail_wing_") && Pmvc01FlightTrailRenderer.isTrailBone(name)) {
            consumer.accept(bone, (info, b, tasks) -> Pmvc01FlightTrailRenderer.captureBone(trailFrame, info, b, info.poseStack()));
        }
        if (parts != null) {
            if ("weapon_right_hand".equals(name)) {
                this.addWeapon(bone, parts.rightHand(), consumer);
            } else if ("weapon_right_arm".equals(name)) {
                this.addWeapon(bone, parts.rightArm(), consumer);
            } else if ("weapon_left_hand".equals(name)) {
                this.addWeapon(bone, parts.leftHand(), consumer);
            } else if ("weapon_left_arm".equals(name)) {
                this.addWeapon(bone, parts.leftArm(), consumer);
            } else if ("weapon_right_shoulder".equals(name)) {
                this.addWeapon(bone, parts.rightShoulder(), consumer);
            } else if ("weapon_left_shoulder".equals(name)) {
                this.addWeapon(bone, parts.leftShoulder(), consumer);
            } else if ("extension_attachment_spine".equals(name)) {
                this.addExtensions(bone, parts.spine(), consumer);
            } else if ("extension_attachment_backpack".equals(name)) {
                this.addExtensions(bone, parts.backpack(), consumer);
            }
        }

        for (GeoBone child : bone.children()) {
            this.addPerBoneRender(child, parts, trailFrame, consumer);
        }
    }

    private void addWeapon(GeoBone bone, @Nullable WeaponPart weapon, BiConsumer<GeoBone, PerBoneRender<LivingEntityRenderState>> consumer) {
        if (weapon != null) {
            consumer.accept(bone, (info, b, tasks) -> this.renderWeapon(weapon, info, b, tasks));
        }
    }

    private void addExtensions(GeoBone bone, List<ExtensionPart> extensions, BiConsumer<GeoBone, PerBoneRender<LivingEntityRenderState>> consumer) {
        for (ExtensionPart extension : extensions) {
            consumer.accept(bone, (info, b, tasks) -> this.renderExtension(extension, info, b, tasks));
        }
    }

    private @Nullable WeaponPart extractWeapon(BasePartsItem.AttachSide side, BasePartsItem.WeaponInterface.WeaponAttachPoint point, int swapSlot, T animatable, float partialTick) {
        MechPartsSwap.View view = animatable.getPartsSwap().view(swapSlot, partialTick);
        ItemStack item = view.stack();
        if (item.isEmpty()) {
            return null;
        }

        boolean armWeaponStoredOnShoulder = point == BasePartsItem.WeaponInterface.WeaponAttachPoint.ATTACH_POINT_SHOULDER
                && item.getItem() instanceof BasePartsItem.WeaponArm
                && (animatable.hasArmWeaponRack()
                || animatable.isArmWeaponRackDeployed(side == BasePartsItem.AttachSide.RIGHT));
        if (item.getItem() instanceof BasePartsItem.Weapon w
                && (point.equals(w.getWeaponAttachPoint()) || armWeaponStoredOnShoulder)) {
            // GeoRenderLayer#renderForBone is invoked after GeckoLib has
            // already applied this bone's transform to the pose stack. The
            // legacy attachment path applies it once more, but doing that to
            // the animated shoulder attachment in FLIGHT doubles its X
            // rotation (for example, an authored 70 degrees becomes 140).
            // Keep the legacy transform everywhere else to avoid changing
            // existing normal/GERWALK weapon placement.
            boolean flightShoulder = animatable.isFlightMode()
                    && point == BasePartsItem.WeaponInterface.WeaponAttachPoint.ATTACH_POINT_SHOULDER;

            w.setParentEntity(animatable);
            w.setSide(side);

            ItemStackRenderState state = RenderUtil.createRenderStateForItem(item,
                    Minecraft.getInstance().getItemModelResolver(), ItemDisplayContext.NONE, animatable);

            int inventorySlot = swapSlot - MechPartsSwap.RIGHT_ARM_WEAPON + Pmvc01Entity.INV_WEAPON_RIGHT_HAND;
            WeaponPart part = new WeaponPart(state, side, flightShoulder,
                    armWeaponStoredOnShoulder ? w.getShoulderStowTransform(side) : null,
                    animatable.isFlightMode() ? w.getFlightRenderTransform(side) : null,
                    BasePartsItem.AttachSide.RIGHT == side && item.getItem() instanceof TenpouItem,
                    Away.of(animatable, view.away(), side == BasePartsItem.AttachSide.RIGHT ? -1 : 1), inventorySlot,
                    animatable.isMeleeStriking(inventorySlot) ? w.getMeleeTrail() : null);

            w.setSide(null);
            w.setParentEntity(null);

            return part;
        }

        return null;
    }

    private void renderWeapon(WeaponPart weapon, RenderPassInfo<LivingEntityRenderState> renderPassInfo, GeoBone bone, SubmitNodeCollector renderTasks) {
        PoseStack poseStack = renderPassInfo.poseStack();
        poseStack.pushPose();

        if (weapon.flightShoulder()) {
            // The recursive bone renderer leaves the matrix translated
            // away from the pivot after applying the bone transform. Move
            // back to the attachment pivot, but do not rotate again.
            // PORT-NOTE(26.3): GeckoLib 5 per-bone tasks already start at the bone pivot, so nothing to do here.
        } else {
            // PORT-NOTE(26.3): 4.x RenderUtils.translateAndRotateMatrixForBone from the pose after translateAwayFromPivotPoint.
            bone.translateAwayFromPivotPoint(poseStack);
            RenderUtil.translateAndRotateMatrixForBone(poseStack, bone);
        }
        weapon.away().apply(poseStack, renderPassInfo);
        if (weapon.stowTransform() != null) {
            applyShoulderStowTransform(poseStack, weapon.stowTransform());
        }
        if (weapon.flightTransform() != null) {
            applyFlightRenderTransform(poseStack, weapon.flightTransform());
        }

        if (weapon.tenpouFlip()) {
            poseStack.pushPose();
            poseStack.rotateDegrees(Axis.YP, 180f);
        }

        MeleeTrailRenderer.Frame trailFrame = renderPassInfo.getGeckolibData(MeleeTrailRenderer.FRAME);
        if (weapon.trail() != null && trailFrame != null) {
            MeleeTrailRenderer.capture(trailFrame, weapon.inventorySlot(), weapon.trail(), renderPassInfo, poseStack);
        }

        // FIX(26.3): 1.20.1 rendered the weapons as items without the entity hurt overlay
        weapon.item().submit(poseStack, renderTasks, renderPassInfo.packedLight(), net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, 0);

        if (weapon.tenpouFlip()) {
            poseStack.popPose();
        }

        poseStack.popPose();
    }

    private static void applyShoulderStowTransform(
            PoseStack poseStack,
            BasePartsItem.WeaponInterface.ShoulderStowTransform transform
    ) {
        poseStack.translate(
                transform.offsetX() / 16.0D,
                transform.offsetY() / 16.0D,
                transform.offsetZ() / 16.0D
        );
        if (transform.rotationX() != 0.0F) {
            poseStack.rotateDegrees(Axis.XP, transform.rotationX());
        }
        if (transform.rotationY() != 0.0F) {
            poseStack.rotateDegrees(Axis.YP, transform.rotationY());
        }
        if (transform.rotationZ() != 0.0F) {
            poseStack.rotateDegrees(Axis.ZP, transform.rotationZ());
        }
    }

    private static void applyFlightRenderTransform(
            PoseStack poseStack, BasePartsItem.WeaponInterface.FlightRenderTransform transform) {
        poseStack.translate(transform.offsetX() / 16.0D,
                transform.offsetY() / 16.0D, transform.offsetZ() / 16.0D);
        if (transform.rotationX() != 0.0F) poseStack.rotateDegrees(Axis.XP, transform.rotationX());
        if (transform.rotationY() != 0.0F) poseStack.rotateDegrees(Axis.YP, transform.rotationY());
        if (transform.rotationZ() != 0.0F) poseStack.rotateDegrees(Axis.ZP, transform.rotationZ());
    }

    private List<ExtensionPart> extractExtensionsSpine(T animatable, float partialTick) {
        var ext1 = animatable.getPartsSwap().view(MechPartsSwap.EXTENSION_1, partialTick);
        var ext2 = animatable.getPartsSwap().view(MechPartsSwap.EXTENSION_2, partialTick);
        var ext1Stack = ext1.stack();
        var ext2Stack = ext2.stack();

        HoverUnitItem hover = null;
        ItemStack hoverStack = null;

        if (!ext1Stack.isEmpty() && ext1Stack.getItem() instanceof HoverUnitItem hui) {
            hover = hui;
            hoverStack = ext1Stack;
        }

        if (!ext2Stack.isEmpty() && ext2Stack.getItem() instanceof HoverUnitItem hui) {
            hover = hui;
            hoverStack = ext2Stack;
        }

        List<ExtensionPart> extensions = new ArrayList<>(1);
        if (hover != null) {
            extensions.add(extractExtension(hoverStack, hover, animatable, hoverStack == ext1Stack ? ext1.away() : ext2.away()));
        }
        return extensions;
    }

    private List<ExtensionPart> extractExtensionsBackpack(T animatable, float partialTick) {
        var ext1 = animatable.getPartsSwap().view(MechPartsSwap.EXTENSION_1, partialTick);
        var ext2 = animatable.getPartsSwap().view(MechPartsSwap.EXTENSION_2, partialTick);
        var ext1Stack = ext1.stack();
        var ext2Stack = ext2.stack();
        List<ExtensionPart> extensions = new ArrayList<>(2);

        if (!ext1Stack.isEmpty() && (
                ext1Stack.getItem() instanceof SBUnitProtoTypeItem
                        || ext1Stack.getItem() instanceof BuilderUnitItem
                        || ext1Stack.getItem() instanceof GliderUnitItem
        )) {
            extensions.add(extractExtension(ext1Stack, (BasePartsItem.Extension)ext1Stack.getItem(), animatable, ext1.away()));
        }

        if (!ext2Stack.isEmpty() && (
                ext2Stack.getItem() instanceof SBUnitProtoTypeItem
                        || ext2Stack.getItem() instanceof BuilderUnitItem
                        || ext2Stack.getItem() instanceof GliderUnitItem
        )) {
            extensions.add(extractExtension(ext2Stack, (BasePartsItem.Extension)ext2Stack.getItem(), animatable, ext2.away()));
        }
        return extensions;
    }

    private ExtensionPart extractExtension(ItemStack extItemStack, BasePartsItem.Extension extItem, T animatable, float away) {
        extItem.setParentEntity(animatable);
        extItem.setSide(BasePartsItem.AttachSide.RIGHT);
        ItemStackRenderState state = RenderUtil.createRenderStateForItem(extItemStack,
                Minecraft.getInstance().getItemModelResolver(), ItemDisplayContext.NONE, animatable);
        extItem.setSide(null);
        extItem.setParentEntity(null);
        return new ExtensionPart(state, Away.of(animatable, away, 0));
    }

    private void renderExtension(ExtensionPart extension, RenderPassInfo<LivingEntityRenderState> renderPassInfo, GeoBone bone, SubmitNodeCollector renderTasks) {
        PoseStack poseStack = renderPassInfo.poseStack();
        poseStack.pushPose();

        // PORT-NOTE(26.3): 4.x RenderUtils.translateAndRotateMatrixForBone from the pose after translateAwayFromPivotPoint.
        bone.translateAwayFromPivotPoint(poseStack);
        RenderUtil.translateAndRotateMatrixForBone(poseStack, bone);

        extension.away().apply(poseStack, renderPassInfo);
        extension.item().submit(poseStack, renderTasks, renderPassInfo.packedLight(), net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, 0); // FIX(26.3): no hurt overlay, as in 1.20.1

        poseStack.popPose();
    }
}
