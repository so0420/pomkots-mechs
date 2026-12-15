package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.npc.pilot.MechPilotEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.npc.trader.MechTraderEntity;
import net.minecraft.resources.Identifier;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import net.minecraft.util.Mth;
import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.Bones;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.PomkotsGeoTickets;
import org.jspecify.annotations.Nullable;

public class MechPilotEntityModel extends GeoModel<MechPilotEntity> implements PomkotsCustomAnimations {
    @Override
    public Identifier getAnimationResource(MechPilotEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "mech_pilot");
    }

    @Override
    public void addAdditionalStateData(MechPilotEntity animatable, @Nullable Object relatedObject, GeoRenderState renderState) {
        // 26.3 port: model/texture come from entity data, captured at extraction.
        // The entity still stores the legacy "geo/<name>.geo.json" model path; GeckoLib 5 ids have no prefix/suffix (guide geckolib.md §9).
        renderState.addGeckolibData(PomkotsGeoTickets.MODEL, Identifier.parse(animatable.getModelLocation())
                .withPath(path -> path.replaceFirst("^geo/", "").replaceFirst("\\.geo\\.json$", "")));
        renderState.addGeckolibData(PomkotsGeoTickets.TEXTURE, Identifier.parse(animatable.getTextureLocation()));
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return renderState.getGeckolibData(PomkotsGeoTickets.MODEL);
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return renderState.getGeckolibData(PomkotsGeoTickets.TEXTURE);
    }

    @Override
    public void setCustomAnimations(RenderPassInfo<?> renderPassInfo, BoneSnapshots snapshots) {
        float netHeadYaw = renderPassInfo.getOrDefaultGeckolibData(PomkotsGeoTickets.NET_HEAD_YAW, 0f);
        float headPitch = renderPassInfo.getOrDefaultGeckolibData(PomkotsGeoTickets.HEAD_PITCH, 0f);

        BoneSnapshot head = snapshots.get("Head").orElse(null);
        if (head != null) {
            Bones.setRotY(head, (netHeadYaw) * Mth.DEG_TO_RAD);
            Bones.setRotX(head, headPitch * Mth.DEG_TO_RAD);
        }
    }
}
