package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.BaseBossEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.Pmb06Entity;
import net.minecraft.resources.Identifier;
import com.geckolib.model.GeoModel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.PomkotsGeoTickets;
import org.jspecify.annotations.Nullable;
import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.Bones;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.constant.dataticket.DataTicket;

public class Pmb06EntityModel extends GeoModel<Pmb06Entity> implements PomkotsCustomAnimations {
    private static final DataTicket<Integer> LASER_LENGTH = DataTicket.create("pomkotsmechs_pmb06_laser_length", Integer.class);

    @Override
    public Identifier getAnimationResource(Pmb06Entity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "pmb06");
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "pmb06");
    }

    @Override
    public void addAdditionalStateData(Pmb06Entity animatable, @Nullable Object relatedObject, GeoRenderState renderState) {
        // 26.3 port: the texture is chosen from entity state at extraction (GeckoLib 5 getters only see the render state)
        renderState.addGeckolibData(PomkotsGeoTickets.TEXTURE, chooseTexture(animatable));
        renderState.addGeckolibData(LASER_LENGTH, animatable.getLaserLength());
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return renderState.getGeckolibData(PomkotsGeoTickets.TEXTURE);
    }

    private Identifier chooseTexture(Pmb06Entity animatable) {
        if (animatable.getAiMode() == BaseBossEntity.AI_MODE_INACTIVE) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/pmb01inactive.png");

        } else {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/pmb05.png");
        }
    }

    @Override
    public void setCustomAnimations(RenderPassInfo<?> renderPassInfo, BoneSnapshots snapshots) {
        float headPitch = renderPassInfo.getOrDefaultGeckolibData(PomkotsGeoTickets.HEAD_PITCH, 0f);

        BoneSnapshot body = snapshots.get("root").orElse(null);
        BoneSnapshot beam = snapshots.get("beam_scale").orElse(null);

        if (beam != null && body != null && renderPassInfo.getOrDefaultGeckolibData(LASER_LENGTH, 0) > 1) {

            Bones.setRotX(beam, (headPitch) * Mth.DEG_TO_RAD);
//            Bones.setRotY(body, netHeadYaw * Mth.DEG_TO_RAD);
            //            var target = animatable.level().getEntity(animatable.getTargetEntityID());
//            if (target != null) {
//                pointBonePitchTowards(beam, animatable.position().add(0,3.6F,0), target.position().add(0, target.getBbHeight() / 2, 0) );
//            } else {
//                Bones.setRotX(beam, headPitch * Mth.DEG_TO_RAD);
//                Bones.setRotY(body, netHeadYaw * Mth.DEG_TO_RAD);
//            }
        }
    }

    public static void pointBonePitchTowards(BoneSnapshot bone, Vec3 fromPos, Vec3 toPos) {
        Vec3 delta = toPos.subtract(fromPos);
        double horizontalDistance = Math.sqrt(delta.x * delta.x + delta.z * delta.z);

        // ピッチ（上向きが負、下向きが正）→ ラジアンで計算
        float pitchRadians = (float) -Math.atan2(delta.y, horizontalDistance);

        // GeckoLibはラジアンで setRotX に設定
        Bones.setRotX(bone, pitchRadians);
    }
}
