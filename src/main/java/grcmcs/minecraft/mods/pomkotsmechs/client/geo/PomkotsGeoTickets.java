package grcmcs.minecraft.mods.pomkotsmechs.client.geo;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** 26.3 port (GeckoLib 5): shared render-state tickets for data models used to read from the entity. */
public final class PomkotsGeoTickets {
    private PomkotsGeoTickets() {}

    /** degrees, GeckoLib 4.x sign */
    public static final DataTicket<Float> NET_HEAD_YAW = DataTicket.create("pomkotsmechs_net_head_yaw", Float.class);
    /** degrees, GeckoLib 4.x sign */
    public static final DataTicket<Float> HEAD_PITCH = DataTicket.create("pomkotsmechs_head_pitch", Float.class);
    public static final DataTicket<Identifier> TEXTURE = DataTicket.create("pomkotsmechs_texture", Identifier.class);
    public static final DataTicket<Identifier> MODEL = DataTicket.create("pomkotsmechs_model", Identifier.class);

    /** Reproduces GeckoLib 4.4.9 EntityModelData netHeadYaw/headPitch. */
    public static void captureLegacyHeadData(Entity e, GeoRenderState s, float pt) {
        float body = e instanceof LivingEntity l ? Mth.rotLerp(pt, l.yBodyRotO, l.yBodyRot) : 0;
        float head = e instanceof LivingEntity l ? Mth.rotLerp(pt, l.yHeadRotO, l.yHeadRot) : 0;
        float net = head - body;
        if (e.isPassenger() && e.getVehicle() instanceof LivingEntity v) {
            body = Mth.rotLerp(pt, v.yBodyRotO, v.yBodyRot);
            net = head - body;
            float clamped = Mth.clamp(Mth.wrapDegrees(net), -85, 85);
            body = head - clamped;
            if (clamped * clamped > 2500f) body += clamped * 0.2f;
            net = head - body;
        }
        s.addGeckolibData(NET_HEAD_YAW, -net);
        s.addGeckolibData(HEAD_PITCH, -Mth.lerp(pt, e.xRotO, e.getXRot()));
    }
}
