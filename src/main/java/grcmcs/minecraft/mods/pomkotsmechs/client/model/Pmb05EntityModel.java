package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.BaseBossEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.Pmb05Entity;
import net.minecraft.resources.Identifier;
import com.geckolib.model.GeoModel;
import net.minecraft.util.Mth;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.PomkotsGeoTickets;
import org.jspecify.annotations.Nullable;
import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.Bones;
import com.geckolib.renderer.base.GeoRenderState;

public class Pmb05EntityModel extends GeoModel<Pmb05Entity> implements PomkotsCustomAnimations {
    @Override
    public Identifier getAnimationResource(Pmb05Entity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "pmb05");
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "pmb05");
    }

    @Override
    public void addAdditionalStateData(Pmb05Entity animatable, @Nullable Object relatedObject, GeoRenderState renderState) {
        // 26.3 port: the texture is chosen from entity state at extraction (GeckoLib 5 getters only see the render state)
        renderState.addGeckolibData(PomkotsGeoTickets.TEXTURE, chooseTexture(animatable));
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return renderState.getGeckolibData(PomkotsGeoTickets.TEXTURE);
    }

    private Identifier chooseTexture(Pmb05Entity animatable) {
        if (animatable.getAiMode() == BaseBossEntity.AI_MODE_INACTIVE) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/pmb01inactive.png");

        } else {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/pmb05.png");
        }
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
