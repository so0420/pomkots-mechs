package grcmcs.minecraft.mods.pomkotsmechs.client.model.parts;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.DenebItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.VegaItem;
import net.minecraft.resources.Identifier;

public class VegaItemModel {
    public static String name = VegaItem.SERIES_NAME;

    public static class Head extends BasePartsItemModel<VegaItem.Head> {
        @Override
        public Identifier getModelResource(VegaItem.Head animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, name + "head");
        }
    }

    public static class Body extends BasePartsItemModel<VegaItem.Body> {
        @Override
        public Identifier getModelResource(VegaItem.Body animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, name + "body");
        }
    }

    public static class Arm extends BasePartsItemModel<VegaItem.Arm> {
        @Override
        public Identifier getModelResource(VegaItem.Arm animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, name + "arm");
        }
    }

    public static class Legs extends BasePartsItemModel<VegaItem.Legs> {
        @Override
        public Identifier getModelResource(VegaItem.Legs animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, name + "legs");
        }
    }
}
