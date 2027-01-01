package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.PerBoneRender;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.geckolib.util.RenderUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.JetFold;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.flight.FlightMode;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.BossPartsItem;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.Bones;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.PomkotsCustomAnimations;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.Pmvc01EntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.BasePartsItemModel;
import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.parts.BasePartsItemRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.parts.CustomPaintTextures;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.Pmb99Entity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.MechPartsSwap;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.Pmvc01Entity;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.BasePartsItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.CachedBoneFinder;
import grcmcs.minecraft.mods.pomkotsmechs.util.Utils;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;

public class Pmvc01EntityRenderer extends PomkotsGeoEntityRenderer<Pmvc01Entity, LivingEntityRenderState> {

    /** Blockbench pivot of pmvc01.geo.json's roll bone, converted from pixels. */
    private static final double FLIGHT_ROLL_PIVOT_Y = 53.0D / 16.0D;

    /**
     * PORT-NOTE(26.3): everything the 4.x renderer read from the entity while rendering, captured during extraction.
     * The seat/camera write-backs go through sinks bound to the entity (called on the render thread, as in 4.x).
     */
    private record Pmvc01Visuals(@Nullable Vec3 pmb99SeatPos,
                                 boolean flightMode, boolean flightSuperBoost, double vibrationTime,
                                 float flightPitch, float flightPitchFlip, float flightRoll, float partsYaw,
                                 boolean hideFlightUnit, Identifier flightUnitTexture,
                                 boolean hideLeftShoulderHunger, boolean hideRightShoulderHunger,
                                 CachedBoneFinder boneFinder, List<FramePart> parts,
                                 boolean shouldRenderCockpit,
                                 @Nullable Consumer<Vec3> seatSink, @Nullable Consumer<Vec3> mainCameraSink,
                                 RenderUtils.@Nullable BarData hud, float jetPlane, float jetWings) {}

    /** A head, body, arms or legs part; away tells how far it is from its place while it is being swapped. */
    private record FramePart(ItemStackRenderState item, int slot, float away) {}

    private static final DataTicket<MechPoseBlender.Frame> POSE_BLEND = DataTicket.create("pomkotsmechs_pmvc01_pose_blend", MechPoseBlender.Frame.class);

    private static final DataTicket<Pmvc01Visuals> VISUALS = DataTicket.create("pomkotsmechs_pmvc01_visuals", Pmvc01Visuals.class);

    public Pmvc01EntityRenderer(EntityRendererProvider.Context renderManager) {
        this(renderManager, new Pmvc01EntityModel());
    }

    public Pmvc01EntityRenderer(EntityRendererProvider.Context renderManager, Pmvc01EntityModel model) {
        super(renderManager, model);
        // PORT-NOTE(26.3): 4.x set scaleWidth/scaleHeight to DEFAULT_SCALE in preApplyRenderLayers every frame (a constant).
        withScale(Pmvc01Entity.DEFAULT_SCALE, Pmvc01Entity.DEFAULT_SCALE);
        withRenderLayer(new Pmvc01EntityPartsLayer<>(this));
        // PORT-NOTE(26.3): replaces the 4.x renderRecursively override that switched the render type for these bones.
        withRenderLayer(new FlightUnitTextureLayer(this, "flight_booster_root"));
        withRenderLayer(new FlightUnitTextureLayer(this, "flight_wing_root"));
    }

    @Override
    public void addRenderData(Pmvc01Entity animatable, Void relatedObject, LivingEntityRenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);

        String color = BasePartsItemModel.getColorName(animatable.getTextureColor());
        Identifier texture = CustomPaintTextures.forColor(Identifier.fromNamespaceAndPath(PomkotsMechs.MODID,
                "textures/entity/parts/" + color + ".png"), animatable.getTextureColor());
        boolean hasDriver = animatable.getDrivingPassenger() != null;
        // the PMB13 torso brings its own wings and engines
        boolean jet = animatable.hasFlightUnit() && animatable.getBodyParts().getItem() instanceof BossPartsItem.Body body
                && body.isJet();

        renderState.addGeckolibData(VISUALS, new Pmvc01Visuals(
                //@JOKE
                animatable.getVehicle() instanceof Pmb99Entity pmb99 ? pmb99.seatPos : null,
                animatable.isFlightMode(), animatable.isFlightSuperBoost(), animatable.tickCount + partialTick,
                Mth.lerp(partialTick, animatable.xRotO, animatable.getXRot()),
                animatable.getFlightVisualPitchFlip(partialTick),
                animatable.getFlightTurnBank(partialTick) + animatable.getFlightVisualRoll(partialTick),
                lerpYaw(partialTick, animatable.yBodyRotO, animatable.yBodyRot) + 180,
                jet || !animatable.hasFlightUnit(), texture,
                animatable.getLeftShoulderWeapon().isEmpty(), animatable.getRightShoulderWeapon().isEmpty(),
                animatable.getBoneFinder(), extractParts(animatable, partialTick),
                Utils.shouldRenderCockpit(animatable),
                hasDriver ? seat -> animatable.setClientSeatRenderPosition(seat, partialTick) : null,
                hasDriver ? animatable::setMainCameraPosition : null,
                RenderUtils.captureAdditionalHud2(animatable, 1),
                jet ? animatable.getFlightModeWeight(partialTick, mode -> mode == FlightMode.FLIGHT) : 0,
                jet ? animatable.getFlightModeWeight(partialTick, mode -> mode != FlightMode.NORMAL) : 0));
        renderState.addGeckolibData(Pmvc01FlightTrailRenderer.FRAME, Pmvc01FlightTrailRenderer.captureFrame(animatable, partialTick, jet));
        renderState.addGeckolibData(MeleeTrailRenderer.FRAME, MeleeTrailRenderer.captureFrame(animatable, partialTick));
        renderState.addGeckolibData(MechMaintenanceRenderer.FRAME, MechMaintenanceRenderer.captureFrame(animatable, partialTick));
        renderState.addGeckolibData(POSE_BLEND, MechPoseBlender.captureFrame(animatable, partialTick));
    }

    @Override
    public void adjustRenderPose(RenderPassInfo<LivingEntityRenderState> renderPassInfo) {
        //@JOKE
        Pmvc01Visuals d = renderPassInfo.getGeckolibData(VISUALS);
        if (d != null && d.pmb99SeatPos() != null) {
            renderPassInfo.poseStack().translate(d.pmb99SeatPos().x, d.pmb99SeatPos().y, d.pmb99SeatPos().z);
        }

        super.adjustRenderPose(renderPassInfo);
    }

    @Override
    protected void applyRotations(RenderPassInfo<LivingEntityRenderState> renderPassInfo, PoseStack poseStack, float nativeScale) {
        super.applyRotations(renderPassInfo, poseStack, nativeScale);
        Pmvc01Visuals d = renderPassInfo.getGeckolibData(VISUALS);
        if (d == null) return;
        applyFlightBoostVibration(poseStack, d);
        if (d.flightMode()) {
            poseStack.rotateDegrees(Axis.XP, -d.flightPitch());
        }
        applyFlightPitchFlip(poseStack, d);
        if (d.flightMode()) {
            applyFlightRoll(poseStack, d);
        }
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
        Pmvc01Visuals d = renderPassInfo.getGeckolibData(VISUALS);
        if (d != null) {
            d.boneFinder().setModel(renderPassInfo.model());
            boolean hideFlightUnit = d.hideFlightUnit();
            // PORT-NOTE(26.3): the flight unit bones are always skipped in the main pass and drawn by FlightUnitTextureLayer
            // with the parts texture (4.x swapped the render type in renderRecursively); hideFlightUnit skips that layer.
            snapshots.ifPresent("flight_wing_root", bone -> Bones.setHidden(bone, true));
            snapshots.ifPresent("flight_booster_root", bone -> Bones.setHidden(bone, true));
            setWeaponsVisibility(snapshots, d);
//        setBoosterVisibilitty(model, animatable);
//        rotateBooster(animatable, 0, 0);
        }
        PomkotsCustomAnimations.apply(getGeoModel(), renderPassInfo, snapshots);
        MechPoseBlender.Frame poseBlend = renderPassInfo.getGeckolibData(POSE_BLEND);
        if (poseBlend != null) MechPoseBlender.apply(poseBlend, snapshots);
        if (d != null) {
            d.boneFinder().setJetFold(d.jetPlane(), d.jetWings(), d.flightSuperBoost());
            JetFold.of(d.boneFinder()).poseMech(snapshots);
            // PORT-NOTE(26.3): parts copy the mech's final bone values (4.x read the mech GeoBones directly).
            BasePartsItemRenderer.captureMechBones(d.boneFinder(), snapshots);
        }
    }

    @Override
    public void postRenderPass(RenderPassInfo<LivingEntityRenderState> renderPassInfo, SubmitNodeCollector renderTasks) {
        Pmvc01Visuals d = renderPassInfo.getGeckolibData(VISUALS);
        if (d == null) {
            super.postRenderPass(renderPassInfo, renderTasks);
            return;
        }

        // PORT-NOTE(26.3): 4.x read the bone matrices right after super.actuallyRender. The bones are posed here
        // explicitly so the seat/camera are written in the same frame; this also computes the bone values the parts copy.
        renderPassInfo.renderPosed(() -> {
            if (d.seatSink() != null) {
                d.seatSink().accept(getRenderedSeatBoneOffset(renderPassInfo));
                d.mainCameraSink().accept(getMainCameraPosition(renderPassInfo, d.shouldRenderCockpit(), Pmvc01Entity.DEFAULT_SCALE));
            }
        });

        PoseStack poseStack = renderPassInfo.poseStack();
        // PORT-NOTE(26.3): 4.x drew the parts and the HUD inside actuallyRender, i.e. under the model scale and the
        // @JOKE Pmb99 seat translation; the pose stack is back at the entity origin here.
        poseStack.pushPose();
        poseStack.scale(Pmvc01Entity.DEFAULT_SCALE, Pmvc01Entity.DEFAULT_SCALE, Pmvc01Entity.DEFAULT_SCALE);
        //@JOKE
        if (d.pmb99SeatPos() != null) {
            poseStack.translate(d.pmb99SeatPos().x, d.pmb99SeatPos().y, d.pmb99SeatPos().z);
        }

        this.renderParts(poseStack, d, renderPassInfo, renderTasks);

        RenderUtils.submitBars(d.hud(), poseStack, renderTasks, renderPassInfo.cameraState());

        poseStack.popPose();

        super.postRenderPass(renderPassInfo, renderTasks);
        Pmvc01FlightTrailRenderer.Frame trailFrame = renderPassInfo.getGeckolibData(Pmvc01FlightTrailRenderer.FRAME);
        if (trailFrame != null) {
            Pmvc01FlightTrailRenderer.render(poseStack, trailFrame, renderTasks);
        }
        MeleeTrailRenderer.Frame meleeFrame = renderPassInfo.getGeckolibData(MeleeTrailRenderer.FRAME);
        if (meleeFrame != null) {
            MeleeTrailRenderer.render(poseStack, meleeFrame, renderTasks);
        }
        MechMaintenanceRenderer.Frame maintenance = renderPassInfo.getGeckolibData(MechMaintenanceRenderer.FRAME);
        if (maintenance != null && maintenance.active()) {
            renderPassInfo.renderPosed(() -> {
                Map<String, Vector3f> positions = new HashMap<>();
                MechMaintenanceRenderer.render(poseStack, maintenance, name -> positions.computeIfAbsent(name, n ->
                        renderPassInfo.model().getBone(n).map(bone -> getBonePosition(renderPassInfo, bone).toVector3f())
                                .orElseGet(() -> new Vector3f(0, 3, 0))), renderPassInfo.packedLight(), renderTasks);
            });
        }
    }

    private void applyFlightPitchFlip(PoseStack poseStack, Pmvc01Visuals d) {
        float flip = d.flightPitchFlip();
        if (Math.abs(flip) < 0.001F) return;

        poseStack.translate(0.0D, FLIGHT_ROLL_PIVOT_Y, 0.0D);
        poseStack.rotateDegrees(Axis.XP, flip);
        poseStack.translate(0.0D, -FLIGHT_ROLL_PIVOT_Y, 0.0D);
    }

    private void applyFlightRoll(PoseStack poseStack, Pmvc01Visuals d) {
        float roll = d.flightRoll();
        if (Math.abs(roll) < 0.001F) return;

        // Rotate around the same point as the model's `roll` bone instead of
        // the entity render origin at its feet.
        poseStack.translate(0.0D, FLIGHT_ROLL_PIVOT_Y, 0.0D);
        poseStack.rotateDegrees(Axis.ZP, roll);
        poseStack.translate(0.0D, -FLIGHT_ROLL_PIVOT_Y, 0.0D);
    }

    public void renderParts(PoseStack poseStack, Pmvc01Visuals d, RenderPassInfo<LivingEntityRenderState> renderPassInfo, SubmitNodeCollector renderTasks) {

        poseStack.pushPose();
        float yaw = d.partsYaw();
        poseStack.rotateDegrees(Axis.YP, -yaw); // 反転を考慮

        if (d.flightMode()) {
            poseStack.rotateDegrees(Axis.XP, -d.flightPitch());
        }
        applyFlightPitchFlip(poseStack, d);
        if (d.flightMode()) {
            applyFlightRoll(poseStack, d);
        }
        for (FramePart part : d.parts()) {
            poseStack.pushPose();
            float away = part.away();
            switch (part.slot()) {
                case MechPartsSwap.HEAD -> moveAway(poseStack, away, 5.0F, 2.6F, 0);
                case MechPartsSwap.BODY -> moveAway(poseStack, away, 3.8F, 0.6F, 3.2F);
                // arms and legs: left and right go opposite ways, which only the part's own bones can do
                default -> {}
            }
            // FIX(26.3): 1.20.1 rendered the parts as items without the entity hurt overlay
            part.item().submit(poseStack, renderTasks, renderPassInfo.packedLight(), net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }

        poseStack.popPose();

    }

    /** The part keeps its size until it is well clear of the mech, then it shrinks away. */
    static float awayScale(float away) {
        return Math.max(0.001F, 1 - Mth.clamp((away - 0.65F) / 0.35F, 0, 1));
    }

    private static void moveAway(PoseStack poseStack, float away, float pivotY, float up, float back) {
        if (away <= 0) return;
        poseStack.translate(0, pivotY + up * away, back * away);
        float scale = awayScale(away);
        poseStack.scale(scale, scale, scale);
        poseStack.translate(0, -pivotY, 0);
    }

    private static float lerpYaw(float partialTick, float prevYaw, float currentYaw) {
        float delta = Mth.wrapDegrees(currentYaw - prevYaw); // 角度差を -180～180° に正規化
        return prevYaw + partialTick * delta; // 補間
    }

    // PORT-NOTE(26.3): 4.x renderPart drew the item immediately; the item render states are now built during extraction
    // (with the same static item context) and submitted by renderParts.
    private List<FramePart> extractParts(Pmvc01Entity animatable, float partialTick) {
        List<FramePart> parts = new ArrayList<>(4);
        extractPart(MechPartsSwap.HEAD, item -> item instanceof BasePartsItem.Head, animatable, partialTick, parts);
        extractPart(MechPartsSwap.BODY, item -> item instanceof BasePartsItem.Body, animatable, partialTick, parts);
        extractPart(MechPartsSwap.ARMS, item -> item instanceof BasePartsItem.Arm, animatable, partialTick, parts);
        extractPart(MechPartsSwap.LEGS, item -> item instanceof BasePartsItem.Legs, animatable, partialTick, parts);
        return parts;
    }

    private void extractPart(int slot, Predicate<Item> isTarget, Pmvc01Entity animatable, float partialTick, List<FramePart> parts) {
        MechPartsSwap.View view = animatable.getPartsSwap().view(slot, partialTick);
        ItemStack itemStack = view.stack();
        if (!itemStack.isEmpty() && itemStack.getItem() instanceof BasePartsItem part && isTarget.test(part)) {
            part.setParentEntity(animatable);
            part.setCachedBoneFinder(animatable.getBoneFinder());
            animatable.getBoneFinder().setLimbsAway(view.away());
            parts.add(new FramePart(RenderUtil.createRenderStateForItem(itemStack, this.itemModelResolver, ItemDisplayContext.NONE, animatable),
                    slot, view.away()));
            animatable.getBoneFinder().setLimbsAway(0);
            part.setCachedBoneFinder(null);
            part.setParentEntity(null);
        }
    }

    /** Bone pivot relative to the pre-render pose: the 4.x getLocalPosition (world position minus entity position). */
    private static Vec3 getBonePosition(RenderPassInfo<?> renderPassInfo, GeoBone bone) {
        PoseStack poseStack = new PoseStack();
        poseStack.last().set(renderPassInfo.getModelRenderMatrixPose());
        RenderUtil.transformToBone(poseStack, bone);
        Matrix4f local = RenderUtil.extractPoseFromRoot(poseStack.last().pose(), renderPassInfo.getPreRenderMatrixState());
        return RenderUtil.renderPoseToPosition(local, 1, 1, 1);
    }

    private Vec3 getSeatPosition(RenderPassInfo<?> renderPassInfo) {
        if (renderPassInfo.model() != null) {
            GeoBone vcSeat = renderPassInfo.model().getBone("head").get();
            GeoBone vcRoot = renderPassInfo.model().getBone("root").get();

            Vec3 seatPos = getBonePosition(renderPassInfo, vcSeat);
            Vec3 rootPos = getBonePosition(renderPassInfo, vcRoot);

            return new Vec3(
                    seatPos.x * Pmvc01Entity.DEFAULT_SCALE - rootPos.x * Pmvc01Entity.DEFAULT_SCALE,
                    seatPos.y * Pmvc01Entity.DEFAULT_SCALE - rootPos.y * Pmvc01Entity.DEFAULT_SCALE - 4.2F,
                    seatPos.z * Pmvc01Entity.DEFAULT_SCALE - rootPos.z * Pmvc01Entity.DEFAULT_SCALE);
        } else {
            return Vec3.ZERO;
        }
    }

    private void applyFlightBoostVibration(PoseStack poseStack, Pmvc01Visuals d) {
        if (!d.flightMode() || !d.flightSuperBoost()) return;
        double time = d.vibrationTime();
        poseStack.translate(Math.sin(time * 2.7D) * 0.055D,
                Math.sin(time * 3.9D) * 0.040D, 0.0D);
    }

    /**
     * Reads the seat after GeckoLib has rendered the complete bone hierarchy.
     * World-space translation is removed by subtracting the root bone, while
     * the exact yaw/pitch/roll/transition matrices used for this frame remain.
     */
    private Vec3 getRenderedSeatBoneOffset(RenderPassInfo<?> renderPassInfo) {
        if (renderPassInfo.model() == null) return Vec3.ZERO;

        GeoBone seat = renderPassInfo.model().getBone("head").orElse(null);
        GeoBone root = renderPassInfo.model().getBone("root").orElse(null);
        if (seat == null || root == null) {
            Vec3 fallback = getSeatPosition(renderPassInfo);
            return fallback.add(0.0D, 4.2D, 0.0D);
        }

        Vec3 seatWorld = getBonePosition(renderPassInfo, seat);
        Vec3 rootWorld = getBonePosition(renderPassInfo, root);
        return new Vec3(
                seatWorld.x - rootWorld.x,
                seatWorld.y - rootWorld.y,
                seatWorld.z - rootWorld.z);
    }

    private Vec3 getMainCameraPosition(RenderPassInfo<?> renderPassInfo, boolean shouldRenderCockpit, float scale) {
        if (renderPassInfo.model() != null) {
            GeoBone vcSeat = null;

            if (shouldRenderCockpit) {
                vcSeat = renderPassInfo.model().getBone("eyecam").get();
            } else {
                vcSeat = renderPassInfo.model().getBone("maincam").get();
            }

            Vec3 seatPos = getBonePosition(renderPassInfo, vcSeat);

            return new Vec3(
                    seatPos.x,
                    seatPos.y * scale,
                    seatPos.z
            );

        } else {
            return Vec3.ZERO;
        }
    }

    private void setWeaponsVisibility(BoneSnapshots snapshots, Pmvc01Visuals d) {

        Bones.setHidden(snapshots.get("left_shoulder_hunger").get(), d.hideLeftShoulderHunger());
        Bones.setHidden(snapshots.get("right_shoulder_hunger").get(), d.hideRightShoulderHunger());
    }

    /** The supply robot and the melee weapons with their trails are part of the mech's rendering, but reach far out of its box. */
    @Override
    protected AABB getBoundingBoxForCulling(Pmvc01Entity entity, float partialTick) {
        AABB box = super.getBoundingBoxForCulling(entity, partialTick);
        boolean reachesOut = entity.getSupplyEndTime() != 0 || entity.getRepairEndTime() != 0 || MeleeTrailRenderer.hasTrail(entity);
        for (int slot = Pmvc01Entity.INV_WEAPON_RIGHT_HAND; slot <= Pmvc01Entity.INV_WEAPON_LEFT_SHOULDER && !reachesOut; slot++) {
            reachesOut = entity.isMeleeStriking(slot);
        }
        return reachesOut ? box.inflate(30) : box;
    }

    @Override
    public boolean shouldShowName(Pmvc01Entity entity, double distToCameraSq) {
        return false;
    }

    /**
     * PORT-NOTE(26.3): 4.x renderRecursively rendered the flight_booster_root / flight_wing_root bones (and their
     * children) with the parts colour texture. GeckoLib 5 has no per-bone render type, so the bone subtree is skipped
     * in the main pass and drawn here with that texture, at the same pose.
     */
    private static class FlightUnitTextureLayer extends GeoRenderLayer<Pmvc01Entity, Void, LivingEntityRenderState> {
        private final String boneName;

        FlightUnitTextureLayer(Pmvc01EntityRenderer renderer, String boneName) {
            super(renderer);
            this.boneName = boneName;
        }

        @Override
        protected Identifier getTextureResource(LivingEntityRenderState renderState) {
            return renderState.getGeckolibData(VISUALS).flightUnitTexture();
        }

        @Override
        public void addPerBoneRender(RenderPassInfo<LivingEntityRenderState> renderPassInfo, BiConsumer<GeoBone, PerBoneRender<LivingEntityRenderState>> consumer) {
            Pmvc01Visuals d = renderPassInfo.getGeckolibData(VISUALS);
            if (!renderPassInfo.willRender() || d == null || d.hideFlightUnit()) return;
            renderPassInfo.model().getBone(this.boneName).ifPresent(bone -> consumer.accept(bone, this::renderBone));
        }

        private void renderBone(RenderPassInfo<LivingEntityRenderState> renderPassInfo, GeoBone bone, SubmitNodeCollector renderTasks) {
            RenderType renderType = this.renderer.getRenderType(renderPassInfo.renderState(), getTextureResource(renderPassInfo.renderState()));
            if (renderType == null) return;
            int packedLight = renderPassInfo.packedLight();
            int packedOverlay = renderPassInfo.packedOverlay();
            int renderColor = renderPassInfo.renderColor();

            renderTasks.submitCustomGeometry(renderPassInfo.poseStack(), renderType, (pose, buffer) -> {
                PoseStack poseStack = renderPassInfo.poseStack();

                poseStack.pushPose();
                poseStack.last().set(pose);
                renderPassInfo.renderPosed(() -> {
                    bone.translateAwayFromPivotPoint(poseStack);

                    if (bone instanceof CuboidGeoBone cuboidBone) {
                        for (GeoCube cube : cuboidBone.cubes) {
                            poseStack.pushPose();
                            cube.render(poseStack, buffer, packedLight, packedOverlay, renderColor);
                            poseStack.popPose();
                        }
                    }

                    for (GeoBone child : bone.children()) {
                        poseStack.pushPose();
                        RenderUtil.prepMatrixForBoneAndUpdateListeners(poseStack, child, renderPassInfo);
                        child.render(renderPassInfo, poseStack, buffer, packedLight, packedOverlay, renderColor);
                        child.renderChildren(renderPassInfo, poseStack, buffer, packedLight, packedOverlay, renderColor);
                        poseStack.popPose();
                    }
                });
                poseStack.popPose();
            });
        }
    }
}
