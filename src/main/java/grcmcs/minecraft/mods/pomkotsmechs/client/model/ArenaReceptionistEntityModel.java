package grcmcs.minecraft.mods.pomkotsmechs.client.model;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.npc.ArenaReceptionistEntity;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

public class ArenaReceptionistEntityModel extends GeoModel<ArenaReceptionistEntity> {
    @Override
    public Identifier getAnimationResource(ArenaReceptionistEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/mech_pilot.animation.json");
    }

    @Override
    public Identifier getModelResource(ArenaReceptionistEntity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/mech_pilot_slim.geo.json");
    }

    @Override
    public Identifier getTextureResource(ArenaReceptionistEntity animatable) {
        return Identifier.fromNamespaceAndPath("minecraft", "textures/entity/player/slim/efe.png");
    }

    @Override
    public void setCustomAnimations(ArenaReceptionistEntity animatable, long instanceId, AnimationState animationState) {
        EntityModelData entityData = (EntityModelData) animationState.getData(DataTickets.ENTITY_MODEL_DATA);

        CoreGeoBone head = getAnimationProcessor().getBone("Head");
        if (head != null) {
            head.setRotY((entityData.netHeadYaw()) * Mth.DEG_TO_RAD);
            head.setRotX(entityData.headPitch() * Mth.DEG_TO_RAD);
        }
    }
}
