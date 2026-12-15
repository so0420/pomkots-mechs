package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.BaseBossEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.Pmb01mk2Entity;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class Pmb01mk2EntityModel extends GeoModel<Pmb01mk2Entity> {
    @Override
    public Identifier getAnimationResource(Pmb01mk2Entity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/pmb01mk2.animation.json");
    }

    @Override
    public Identifier getModelResource(Pmb01mk2Entity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/pmb01mk2.geo.json");
    }

    @Override
    public Identifier getTextureResource(Pmb01mk2Entity animatable) {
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
