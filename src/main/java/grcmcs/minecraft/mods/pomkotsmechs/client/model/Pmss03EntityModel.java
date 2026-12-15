package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.mob.tiny.Pmss02Entity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.mob.tiny.Pmss03Entity;
import net.minecraft.resources.Identifier;
import com.geckolib.model.GeoModel;
import net.minecraft.util.Mth;
import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.Bones;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.PomkotsGeoTickets;
import com.geckolib.renderer.base.GeoRenderState;

public class Pmss03EntityModel extends GeoModel<Pmss03Entity> implements PomkotsCustomAnimations {
    @Override
    public Identifier getAnimationResource(Pmss03Entity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "pmss03");
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "pmss03");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/pms01.png");
    }

    @Override
    public void setCustomAnimations(RenderPassInfo<?> renderPassInfo, BoneSnapshots snapshots) {
        float netHeadYaw = renderPassInfo.getOrDefaultGeckolibData(PomkotsGeoTickets.NET_HEAD_YAW, 0f);
        float headPitch = renderPassInfo.getOrDefaultGeckolibData(PomkotsGeoTickets.HEAD_PITCH, 0f);

        BoneSnapshot head = snapshots.get("head").orElse(null);
        if (head != null) {
            Bones.setRotY(head, netHeadYaw * Mth.DEG_TO_RAD);
            Bones.setRotX(head, headPitch * Mth.DEG_TO_RAD);
        }
    }
}
