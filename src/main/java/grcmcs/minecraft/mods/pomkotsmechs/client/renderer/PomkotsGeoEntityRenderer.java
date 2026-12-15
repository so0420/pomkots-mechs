package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import grcmcs.minecraft.mods.pomkotsmechs.client.geo.PomkotsGeoTickets;
import grcmcs.minecraft.mods.pomkotsmechs.entity.PomkotsNoCulling;
import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.constant.DataTickets;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * 26.3 port (GeckoLib 5): shared base that restores GeckoLib 4.4.9 behaviour (guide/geckolib.md §4.1, §5).
 * R must be LivingEntityRenderState for LivingEntity subclasses, EntityRenderState otherwise.
 */
public class PomkotsGeoEntityRenderer<T extends Entity & GeoAnimatable, R extends EntityRenderState>
        extends GeoEntityRenderer<T, R> {
    public PomkotsGeoEntityRenderer(EntityRendererProvider.Context ctx, GeoModel<T> model) {
        super(ctx, model);
    }

    @Override
    public void addRenderData(T e, Void unused, R s, float pt) {
        // 4.4.9 isMoving formula
        float limbSwingAmount = 0;
        if (e instanceof LivingEntity l && !e.isPassenger() && e.isAlive())
            limbSwingAmount = Math.min(l.walkAnimation.speed(pt), 1f);
        Vec3 v = e.getDeltaMovement();
        float avgVelocity = (float) (Math.abs(v.x) + Math.abs(v.z) / 2f);   // 4.4.9 precedence kept on purpose
        s.addGeckolibData(DataTickets.IS_MOVING, avgVelocity >= getMotionAnimThreshold(e) && limbSwingAmount != 0);
        // 4.4.9 did not yaw-rotate non-living entities
        if (!(e instanceof LivingEntity)) s.addGeckolibData(DataTickets.ENTITY_BODY_YAW, 0f);
        // legacy head data (EntityModelData netHeadYaw/headPitch)
        PomkotsGeoTickets.captureLegacyHeadData(e, s, pt);
    }

    // PORT-NOTE(26.3): replaces the removed Entity.noCulling flag (see PomkotsNoCulling)
    @Override
    protected boolean affectedByCulling(T entity) {
        if (entity instanceof PomkotsNoCulling n && n.isNoCulling()) return false;
        return super.affectedByCulling(entity);
    }
}
