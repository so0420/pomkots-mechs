package grcmcs.minecraft.mods.pomkotsmechs.client.model.turret;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.turret.Pmt03Entity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.turret.Pmt04Entity;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

public class Pmt04EntityModel extends GeoModel<Pmt04Entity> {
    @Override
    public Identifier getAnimationResource(Pmt04Entity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "animations/pmt04.animation.json");
    }

    @Override
    public Identifier getModelResource(Pmt04Entity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/pmt04.geo.json");
    }

    @Override
    public Identifier getTextureResource(Pmt04Entity animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "textures/entity/pms01.png");
    }
}
