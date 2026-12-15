package grcmcs.minecraft.mods.pomkotsmechs.client.model.parts;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.*;
import net.minecraft.resources.Identifier;

public class AldebaranItemModel {
    public static String name = AldebaranItem.SERIES_NAME;

    public static class Head extends BasePartsItemModel<AldebaranItem.Head> {
        @Override
        public Identifier getModelResource(AldebaranItem.Head animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, name + "head");
        }
    }

    public static class Body extends BasePartsItemModel<AldebaranItem.Body> {
        @Override
        public Identifier getModelResource(AldebaranItem.Body animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, name + "body");
        }
    }

    public static class Arm extends BasePartsItemModel<AldebaranItem.Arm> {
        @Override
        public Identifier getModelResource(AldebaranItem.Arm animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, name + "arm");
        }
    }

    public static class Legs extends BasePartsItemModel<AldebaranItem.Legs> {
        @Override
        public Identifier getModelResource(AldebaranItem.Legs animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, name + "legs");
        }
    }
}
