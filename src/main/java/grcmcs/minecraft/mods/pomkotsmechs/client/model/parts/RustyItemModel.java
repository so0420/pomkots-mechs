package grcmcs.minecraft.mods.pomkotsmechs.client.model.parts;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.AltairItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.RustyItem;
import net.minecraft.resources.Identifier;

public class RustyItemModel {
    public static String name = RustyItem.SERIES_NAME;

    public static class Head extends BasePartsItemModel<RustyItem.Head> {
        @Override
        public Identifier getModelResource(RustyItem.Head animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, name + "head");
        }
    }

    public static class Body extends BasePartsItemModel<RustyItem.Body> {
        @Override
        public Identifier getModelResource(RustyItem.Body animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, name + "body");
        }
    }

    public static class Arm extends BasePartsItemModel<RustyItem.Arm> {
        @Override
        public Identifier getModelResource(RustyItem.Arm animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, name + "arm");
        }
    }

    public static class Legs extends BasePartsItemModel<RustyItem.Legs> {
        @Override
        public Identifier getModelResource(RustyItem.Legs animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, name + "legs");
        }
    }
}
