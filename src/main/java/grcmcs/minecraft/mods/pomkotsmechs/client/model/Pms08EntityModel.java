package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.mob.Pms07Entity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.mob.Pms08Entity;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

public class Pms08EntityModel extends GeoModel<Pms08Entity> {
    @Override
    public Identifier getAnimationResource(Pms08Entity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/pms08.animation.json");
    }

    @Override
    public Identifier getModelResource(Pms08Entity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/pms08.geo.json");
    }

    @Override
    public Identifier getTextureResource(Pms08Entity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/pms01.png");
    }

    @Override
    public void setCustomAnimations(Pms08Entity animatable, long instanceId, AnimationState animationState) {
        EntityModelData entityData = (EntityModelData) animationState.getData(DataTickets.ENTITY_MODEL_DATA);

        CoreGeoBone head = getAnimationProcessor().getBone("head");
        if (head != null) {
            head.setRotY(entityData.netHeadYaw() * Mth.DEG_TO_RAD);
            head.setRotX(entityData.headPitch() * Mth.DEG_TO_RAD);
        }
    }
}
