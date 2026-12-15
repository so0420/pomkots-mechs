package grcmcs.minecraft.mods.pomkotsmechs.client.model.parts;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.AltairItem;
import net.minecraft.resources.Identifier;

public class AltairItemModel {
    public static String name = AltairItem.SERIES_NAME;

    public static class Head extends BasePartsItemModel<AltairItem.Head> {
        @Override
        public Identifier getModelResource(AltairItem.Head animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, name + "head");
        }
    }

    public static class Body extends BasePartsItemModel<AltairItem.Body> {
        @Override
        public Identifier getModelResource(AltairItem.Body animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, name + "body");
        }
    }

    public static class Arm extends BasePartsItemModel<AltairItem.Arm> {
        @Override
        public Identifier getModelResource(AltairItem.Arm animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, name + "arm");
        }
    }

    public static class Legs extends BasePartsItemModel<AltairItem.Legs> {
        @Override
        public Identifier getModelResource(AltairItem.Legs animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, name + "legs");
        }
    }
}
