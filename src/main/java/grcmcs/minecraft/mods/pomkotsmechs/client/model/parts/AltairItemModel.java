package grcmcs.minecraft.mods.pomkotsmechs.client.model.parts;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.AltairItem;
import net.minecraft.resources.Identifier;

public class AltairItemModel {
    public static String name = AltairItem.SERIES_NAME;

    public static class Head extends BasePartsItemModel<AltairItem.Head> {
        @Override
        public Identifier getModelResource(AltairItem.Head animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/" + name + "head.geo.json");
        }
    }

    public static class Body extends BasePartsItemModel<AltairItem.Body> {
        @Override
        public Identifier getModelResource(AltairItem.Body animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/" + name + "body.geo.json");
        }
    }

    public static class Arm extends BasePartsItemModel<AltairItem.Arm> {
        @Override
        public Identifier getModelResource(AltairItem.Arm animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/" + name + "arm.geo.json");
        }
    }

    public static class Legs extends BasePartsItemModel<AltairItem.Legs> {
        @Override
        public Identifier getModelResource(AltairItem.Legs animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/" + name + "legs.geo.json");
        }
    }
}
