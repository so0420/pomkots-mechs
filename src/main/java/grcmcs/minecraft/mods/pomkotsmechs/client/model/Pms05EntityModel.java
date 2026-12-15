package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.mob.Pms05Entity;
import net.minecraft.resources.Identifier;
import com.geckolib.model.GeoModel;
import net.minecraft.util.Mth;
import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.Bones;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.PomkotsGeoTickets;
import com.geckolib.renderer.base.GeoRenderState;

public class Pms05EntityModel extends GeoModel<Pms05Entity> implements PomkotsCustomAnimations {
    @Override
    public Identifier getAnimationResource(Pms05Entity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "pms05");
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "pms05");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/pms05.png");
    }

    @Override
    public void setCustomAnimations(RenderPassInfo<?> renderPassInfo, BoneSnapshots snapshots) {
        float netHeadYaw = renderPassInfo.getOrDefaultGeckolibData(PomkotsGeoTickets.NET_HEAD_YAW, 0f);
        float headPitch = renderPassInfo.getOrDefaultGeckolibData(PomkotsGeoTickets.HEAD_PITCH, 0f);

        BoneSnapshot head = snapshots.get("head").orElse(null);
        if (head != null) {
            Bones.setRotY(head, netHeadYaw * Mth.DEG_TO_RAD);
        }

        BoneSnapshot weapon = snapshots.get("weapon").orElse(null);
        if (weapon != null) {
            Bones.setRotX(weapon, headPitch * Mth.DEG_TO_RAD);
        }
    }
}
