package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.mob.Pms08Entity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.mob.Pms09Entity;
import net.minecraft.resources.Identifier;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;

public class Pms09EntityModel extends GeoModel<Pms09Entity> {
    @Override
    public Identifier getAnimationResource(Pms09Entity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "pms09");
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "pms09");
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/pms01.png");
    }

//    @Override
//    public void setCustomAnimations(Pms06Entity animatable, long instanceId, AnimationState animationState) {
//        EntityModelData entityData = (EntityModelData) animationState.getData(DataTickets.ENTITY_MODEL_DATA);
//
//        CoreGeoBone head = getAnimationProcessor().getBone("head");
//        if (head != null) {
//            head.setRotY(entityData.netHeadYaw() * Mth.DEG_TO_RAD);
//        }
//
//        CoreGeoBone weapon = getAnimationProcessor().getBone("weapon");
//        if (weapon != null) {
//            weapon.setRotX(entityData.headPitch() * Mth.DEG_TO_RAD);
//        }
//    }
}
