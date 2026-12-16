package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.builtin.AutoGlowingGeoLayer;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.Bones;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.Pmv01EntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.Pmv01Entity;
import java.util.function.Consumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Pmv01EntityRenderer extends PomkotsGeoEntityRenderer<Pmv01Entity, LivingEntityRenderState> {
    private static final Logger LOGGER = LoggerFactory.getLogger(PomkotsMechs.MODID);

    /** PORT-NOTE(26.3): entity values the 4.x renderer read while rendering, captured during extraction. */
    private record Visuals(boolean subMode, boolean mainMode, Vec3 velocity, boolean jumpPressed,
                           @Nullable Consumer<Vec3> seatSink, RenderUtils.@Nullable BarData hud) {}

    private static final DataTicket<Visuals> VISUALS = DataTicket.create("pomkotsmechs_pmv01_visuals", Visuals.class);

    public Pmv01EntityRenderer(EntityRendererProvider.Context renderManager) {
        this(renderManager, new Pmv01EntityModel());
    }

    public Pmv01EntityRenderer(EntityRendererProvider.Context renderManager, Pmv01EntityModel model) {
        super(renderManager, model);
        // PORT-NOTE(26.3): 4.x assigned this constant scale in preApplyRenderLayers every frame.
        withScale(Pmv01Entity.DEFAULT_SCALE, Pmv01Entity.DEFAULT_SCALE);
        withRenderLayer(new PomkotsGlowingGeoLayer<>(this)); // FIX(26.3): 4.x glowmask preprocessing
    }

    @Override
    public void addRenderData(Pmv01Entity animatable, Void relatedObject, LivingEntityRenderState renderState, float partialTick) {
        super.addRenderData(animatable, relatedObject, renderState, partialTick);
        var vel = animatable.getDeltaMovement();
        vel = vel.yRot((float) Math.toRadians(animatable.getYRot()));
        renderState.addGeckolibData(VISUALS, new Visuals(animatable.isSubMode(), animatable.isMainMode(), vel,
                animatable.getDriverInput() != null && animatable.getDriverInput().isJumpPressed(),
                animatable.getDrivingPassenger() != null ? animatable::setClientSeatPos : null,
                RenderUtils.captureAdditionalHud(animatable)));
    }

    @Override
    public void adjustRenderPose(RenderPassInfo<LivingEntityRenderState> renderPassInfo) {
        super.adjustRenderPose(renderPassInfo);
        Visuals d = renderPassInfo.getGeckolibData(VISUALS);
        if (d == null || d.seatSink() == null) return;
        // PORT-NOTE(26.3): 4.x read getLocalPosition() after super.actuallyRender; the same positions now come from
        // bone position listeners while the model is drawn.
        Vec3[] positions = new Vec3[2];
        renderPassInfo.addBonePositionListener("head", (worldPos, modelPos, localPos) -> {
            positions[0] = localPos;
            publishSeatPosition(positions, d.seatSink());
        });
        renderPassInfo.addBonePositionListener("trot", (worldPos, modelPos, localPos) -> {
            positions[1] = localPos;
            publishSeatPosition(positions, d.seatSink());
        });
    }

    private static void publishSeatPosition(Vec3[] positions, Consumer<Vec3> seatSink) {
        if (positions[0] != null && positions[1] != null) {
            seatSink.accept(getSeatPosition(positions[0], positions[1]));
        }
    }

    private static Vec3 getSeatPosition(Vec3 seatPos, Vec3 rootPos) {
        return new Vec3(
                seatPos.x * Pmv01Entity.DEFAULT_SCALE - rootPos.x * Pmv01Entity.DEFAULT_SCALE,
                seatPos.y * Pmv01Entity.DEFAULT_SCALE - rootPos.y * Pmv01Entity.DEFAULT_SCALE - 2.8F,
                seatPos.z * Pmv01Entity.DEFAULT_SCALE - rootPos.z * Pmv01Entity.DEFAULT_SCALE);
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<LivingEntityRenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
        Visuals d = renderPassInfo.getGeckolibData(VISUALS);
        if (d == null) return;
        setHummerVisibility(snapshots, d.subMode());
        setWeaponsVisibility(snapshots, d.mainMode());
        setBoosterVisibilitty(snapshots, d);
    }

    private void setBoosterVisibilitty(BoneSnapshots snapshots, Visuals d) {
        var vel = d.velocity();

        if (vel.x > 1) {
            Bones.setHidden(snapshots.get("fire_rsb").get(), false);
            Bones.setHidden(snapshots.get("fire_lsb").get(), true);
        } else if (vel.x < -1) {
            Bones.setHidden(snapshots.get("fire_rsb").get(), true);
            Bones.setHidden(snapshots.get("fire_lsb").get(), false);
        } else {
            Bones.setHidden(snapshots.get("fire_rsb").get(), true);
            Bones.setHidden(snapshots.get("fire_lsb").get(), true);
        }

        if (vel.z > 1) {
            Bones.setHidden(snapshots.get("fire_bpcr").get(), false);
            Bones.setHidden(snapshots.get("fire_bpcl").get(), false);
            Bones.setHidden(snapshots.get("fire_rl").get(), false);
            Bones.setHidden(snapshots.get("fire_ll").get(), false);
        } else {
            Bones.setHidden(snapshots.get("fire_bpcr").get(), true);
            Bones.setHidden(snapshots.get("fire_bpcl").get(), true);
            Bones.setHidden(snapshots.get("fire_rl").get(), true);
            Bones.setHidden(snapshots.get("fire_ll").get(), true);
        }

        if (d.jumpPressed()) {
            Bones.setHidden(snapshots.get("fire_bpr").get(), false);
            Bones.setHidden(snapshots.get("fire_bpl").get(), false);
        } else {
            Bones.setHidden(snapshots.get("fire_bpr").get(), true);
            Bones.setHidden(snapshots.get("fire_bpl").get(), true);
        }
    }

    private void setHummerVisibility(BoneSnapshots snapshots, boolean b) {
        Bones.setHidden(snapshots.get("hummer").get(), !b);
    }

    private void setWeaponsVisibility(BoneSnapshots snapshots, boolean b) {
        Bones.setHidden(snapshots.get("gun").get(), !b);
        Bones.setHidden(snapshots.get("pilebunker").get(), !b);
        Bones.setHidden(snapshots.get("vmissile").get(), !b);
        Bones.setHidden(snapshots.get("granadecanon").get(), !b);
    }

    @Override
    public void postRenderPass(RenderPassInfo<LivingEntityRenderState> renderPassInfo, SubmitNodeCollector renderTasks) {
        super.postRenderPass(renderPassInfo, renderTasks);
        // PORT-NOTE(26.3): 4.x drew this HUD at the end of actuallyRender (model scale applied), and the
        // AutoGlowingGeoLayer re-render ran actuallyRender a second time, so the HUD was drawn twice; both draws are kept.
        RenderUtils.submitBarsScaled(renderPassInfo, renderTasks, Pmv01Entity.DEFAULT_SCALE, Pmv01Entity.DEFAULT_SCALE);
        RenderUtils.submitBarsScaled(renderPassInfo, renderTasks, Pmv01Entity.DEFAULT_SCALE, Pmv01Entity.DEFAULT_SCALE);
    }

    // PORT-NOTE(26.3): Entity.noCulling was removed; this vehicle was never culled in 1.20.1.
    @Override
    protected boolean affectedByCulling(Pmv01Entity entity) {
        return false;
    }
}
