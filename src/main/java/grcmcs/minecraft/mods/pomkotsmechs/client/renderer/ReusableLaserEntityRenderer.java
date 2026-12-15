package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.constant.DataTickets;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.Bones;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.ReusableLaserEntityModel;
import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.misc.MissionMarkerRenderTypes;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.custom.ReusableLaserEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class ReusableLaserEntityRenderer extends PomkotsGeoEntityRenderer<ReusableLaserEntity, EntityRenderState> {
    /** PORT-NOTE(26.3): entity values the 4.x renderer read while rendering, captured during extraction. */
    private record LaserData(Vec3 correction, Vec3 direction, float beamLength, float beamWidth, float visualWidthScale,
                             Vec3 origin, Vec3 cameraPosition, int haloColor) {}

    private static final DataTicket<LaserData> LASER = DataTicket.create("pomkotsmechs_reusable_laser", LaserData.class);

    public ReusableLaserEntityRenderer(EntityRendererProvider.Context context) {
        super(context, new ReusableLaserEntityModel());
    }

    @Override
    public RenderType getRenderType(EntityRenderState renderState, Identifier texture) {
        return RenderTypes.entityTranslucent(texture);
    }

    @Override
    public boolean shouldRender(ReusableLaserEntity entity, Frustum frustum,
                                double cameraX, double cameraY, double cameraZ, float partialTick) {
        return true;
    }

    @Override
    public void addRenderData(ReusableLaserEntity entity, Void relatedObject, EntityRenderState renderState, float partialTick) {
        super.addRenderData(entity, relatedObject, renderState, partialTick);
        Vec3 vanillaPosition = entity.getPosition(partialTick);
        Vec3 renderPosition = entity.getInterpolatedRenderPosition(partialTick);
        Vec3 correction = renderPosition.subtract(vanillaPosition);
        renderState.addGeckolibData(LASER, new LaserData(correction, entity.getInterpolatedRenderDirection(partialTick),
                entity.getBeamLength(), entity.getBeamWidth(), entity.getVisualWidthScale(partialTick),
                renderPosition, Minecraft.getInstance().gameRenderer.mainCamera().position(), entity.getHaloColor()));
        // PORT-NOTE(26.3): 4.x passed 0xF000F0 as the model light to super.actuallyRender.
        renderState.addGeckolibData(DataTickets.PACKED_LIGHT, 0xF000F0);
    }

    @Override
    public Vec3 getRenderOffset(EntityRenderState renderState) {
        // PORT-NOTE(26.3): 4.x translated by this correction around super.render.
        LaserData laser = renderState.getGeckolibData(LASER);
        Vec3 offset = super.getRenderOffset(renderState);
        return laser == null ? offset : offset.add(laser.correction());
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<EntityRenderState> renderPassInfo, BoneSnapshots snapshots) {
        super.adjustModelBonesForRender(renderPassInfo, snapshots);
        LaserData laser = renderPassInfo.getGeckolibData(LASER);
        if (laser == null) return;

        BoneSnapshot root = snapshots.get("root").orElse(null);
        Vec3 direction = laser.direction();
        if (root != null && direction.lengthSqr() >= 1.0E-8D) {
            direction = direction.normalize();
            double horizontal = Math.sqrt(direction.x * direction.x + direction.z * direction.z);
            Bones.setRotX(root, (float) Mth.atan2(direction.y, horizontal));
            Bones.setRotY(root, (float) Mth.atan2(direction.x, direction.z));
        }

        BoneSnapshot beam = snapshots.get("beam").orElse(null);
        if (beam != null) {
            beam.setScaleZ(Math.max(0.001F, laser.beamLength()));
            float diameterScale = Math.max(0.001F,
                    laser.beamWidth() * 2.0F * laser.visualWidthScale());
            beam.setScaleX(diameterScale);
            beam.setScaleY(diameterScale);
        }
        BoneSnapshot core = snapshots.get("beam_core").orElse(null);
        BoneSnapshot outer = snapshots.get("beam_outer").orElse(null);
        if (core != null) Bones.setHidden(core, false);
        // Temporary visual test: keep the translucent outer beam disabled.
        // Set this back to false to restore the red outer haze pass.
        if (outer != null) Bones.setHidden(outer, true);
    }

    @Override
    public void postRenderPass(RenderPassInfo<EntityRenderState> renderPassInfo, SubmitNodeCollector renderTasks) {
        super.postRenderPass(renderPassInfo, renderTasks);
        LaserData laser = renderPassInfo.getGeckolibData(LASER);
        if (laser != null) {
            Vec3 direction = laser.direction();
            if (direction.lengthSqr() >= 1.0E-8D) {
                direction = direction.normalize();
            }
            renderHalo(renderPassInfo.poseStack(), renderTasks, laser, direction);
        }
    }

    private void renderHalo(PoseStack poseStack, SubmitNodeCollector renderTasks,
                            LaserData laser, Vec3 direction) {
        if (direction.lengthSqr() < 1.0E-8D || laser.beamLength() <= 0.0F) return;

        Vec3 origin = laser.origin();
        Vec3 toCamera = laser.cameraPosition().subtract(origin);
        Vec3 side = direction.cross(toCamera);
        if (side.lengthSqr() < 1.0E-8D) side = direction.cross(new Vec3(0, 1, 0));
        if (side.lengthSqr() < 1.0E-8D) side = direction.cross(new Vec3(1, 0, 0));
        side = side.normalize();

        float widthScale = laser.visualWidthScale();
        double innerRadius = laser.beamWidth() * 0.75D * widthScale;
        double outerRadius = innerRadius + Math.max(0.35D, laser.beamWidth() * 0.65D) * widthScale;
        Vec3 end = direction.scale(laser.beamLength());
        int color = laser.haloColor();
        int red = color >> 16 & 0xFF;
        int green = color >> 8 & 0xFF;
        int blue = color & 0xFF;

        Vec3 innerA = side.scale(innerRadius);
        Vec3 outerA = side.scale(outerRadius);
        Vec3 innerB = side.scale(-innerRadius);
        Vec3 outerB = side.scale(-outerRadius);
        renderTasks.submitCustomGeometry(poseStack, MissionMarkerRenderTypes.GLOWING_PANELS, (pose, halo) -> {
            renderHaloStrip(halo, pose, end, innerA, outerA, red, green, blue);
            renderHaloStrip(halo, pose, end, innerB, outerB, red, green, blue);
        });
    }

    private static void renderHaloStrip(VertexConsumer buffer, PoseStack.Pose pose, Vec3 end,
                                        Vec3 inner, Vec3 outer, int red, int green, int blue) {
        // Outer edge is fully transparent; the faint color is concentrated at the core silhouette.
        buffer.addVertex(pose, (float) outer.x, (float) outer.y, (float) outer.z)
                .setColor(red, green, blue, 0);
        buffer.addVertex(pose, (float) (end.x + outer.x), (float) (end.y + outer.y), (float) (end.z + outer.z))
                .setColor(red, green, blue, 0);
        buffer.addVertex(pose, (float) (end.x + inner.x), (float) (end.y + inner.y), (float) (end.z + inner.z))
                .setColor(red, green, blue, 72);
        buffer.addVertex(pose, (float) inner.x, (float) inner.y, (float) inner.z)
                .setColor(red, green, blue, 72);
    }
}
