package grcmcs.minecraft.mods.pomkotsmechs.client.model.parts;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.MuknvaliItem;
import net.minecraft.resources.Identifier;

public class MuknvaliItemModel {
    public static String name = MuknvaliItem.SERIES_NAME;

    public static class Head extends BasePartsItemModel<MuknvaliItem.Head> {
        @Override
        public Identifier getModelResource(MuknvaliItem.Head animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, name + "head");
        }
    }

    public static class Body extends BasePartsItemModel<MuknvaliItem.Body> {
        @Override
        public Identifier getModelResource(MuknvaliItem.Body animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, name + "body");
        }
    }

    public static class Arm extends BasePartsItemModel<MuknvaliItem.Arm> {
        @Override
        public Identifier getModelResource(MuknvaliItem.Arm animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, name + "arm");
        }
    }

    public static class Legs extends BasePartsItemModel<MuknvaliItem.Legs> {
        @Override
        public Identifier getModelResource(MuknvaliItem.Legs animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, name + "legs");
        }
    }
}
