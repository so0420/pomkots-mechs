package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.BaseBossEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.Pmb01mk2Entity;
import net.minecraft.resources.Identifier;
import com.geckolib.model.GeoModel;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.PomkotsGeoTickets;
import org.jspecify.annotations.Nullable;
import com.geckolib.renderer.base.GeoRenderState;

public class Pmb01mk2EntityModel extends GeoModel<Pmb01mk2Entity> {
    @Override
    public Identifier getAnimationResource(Pmb01mk2Entity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "pmb01mk2");
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "pmb01mk2");
    }

    @Override
    public void addAdditionalStateData(Pmb01mk2Entity animatable, @Nullable Object relatedObject, GeoRenderState renderState) {
        // 26.3 port: the texture is chosen from entity state at extraction (GeckoLib 5 getters only see the render state)
        renderState.addGeckolibData(PomkotsGeoTickets.TEXTURE, chooseTexture(animatable));
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return renderState.getGeckolibData(PomkotsGeoTickets.TEXTURE);
    }

    private Identifier chooseTexture(Pmb01mk2Entity animatable) {
        if (animatable.getAiMode() == BaseBossEntity.AI_MODE_INACTIVE) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/pmb01inactive.png");

        } else {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/pmb01.png");
        }
    }

//    @Override
//    public void setCustomAnimations(Pmb03Entity animatable, long instanceId, AnimationState animationState) {
//        EntityModelData entityData = (EntityModelData) animationState.getData(DataTickets.ENTITY_MODEL_DATA);
//
//        CoreGeoBone body = getAnimationProcessor().getBone("body");
//        CoreGeoBone wep1 = getAnimationProcessor().getBone("right_gatling");
//        CoreGeoBone wep2 = getAnimationProcessor().getBone("left_gatling");
//
//        if (body != null && wep1 != null) {
//            body.setRotY(entityData.netHeadYaw() * Mth.DEG_TO_RAD);
//            wep1.setRotX(entityData.headPitch() * Mth.DEG_TO_RAD);
//            wep2.setRotX(entityData.headPitch() * Mth.DEG_TO_RAD);
//        }
//    }
}
