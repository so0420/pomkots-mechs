package grcmcs.minecraft.mods.pomkotsmechs.client.model.parts;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.SiriusItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.VegaItem;
import net.minecraft.resources.Identifier;

public class SiriusItemModel {
    public static String name = SiriusItem.SERIES_NAME;

    public static class Head extends BasePartsItemModel<SiriusItem.Head> {
        @Override
        public Identifier getModelResource(SiriusItem.Head animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/" + name + "head.geo.json");
        }
    }

    public static class Body extends BasePartsItemModel<SiriusItem.Body> {
        @Override
        public Identifier getModelResource(SiriusItem.Body animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/" + name + "body.geo.json");
        }
    }

    public static class Arm extends BasePartsItemModel<SiriusItem.Arm> {
        @Override
        public Identifier getModelResource(SiriusItem.Arm animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/" + name + "arm.geo.json");
        }
    }

    public static class Legs extends BasePartsItemModel<SiriusItem.Legs> {
        @Override
        public Identifier getModelResource(SiriusItem.Legs animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "geo/" + name + "legs.geo.json");
        }
    }
}
