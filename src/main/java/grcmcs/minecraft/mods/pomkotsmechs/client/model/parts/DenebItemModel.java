package grcmcs.minecraft.mods.pomkotsmechs.client.model.parts;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.DenebItem;
import net.minecraft.resources.Identifier;

public class DenebItemModel {
    public static String name = DenebItem.SERIES_NAME;

    public static class Head extends BasePartsItemModel<DenebItem.Head> {
        @Override
        public Identifier getModelResource(DenebItem.Head animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, name + "head");
        }
    }

    public static class Body extends BasePartsItemModel<DenebItem.Body> {
        @Override
        public Identifier getModelResource(DenebItem.Body animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, name + "body");
        }
    }

    public static class Arm extends BasePartsItemModel<DenebItem.Arm> {
        @Override
        public Identifier getModelResource(DenebItem.Arm animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, name + "arm");
        }
    }

    public static class Legs extends BasePartsItemModel<DenebItem.Legs> {
        @Override
        public Identifier getModelResource(DenebItem.Legs animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, name + "legs");
        }
    }
}
