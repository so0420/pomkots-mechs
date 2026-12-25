package grcmcs.minecraft.mods.pomkotsmechs.client.model.parts;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.AntaresItem;
import net.minecraft.resources.Identifier;

public class AntaresItemModel {
    public static String name = AntaresItem.SERIES_NAME;
    // Antares uses its own per-face painted atlas instead of the shared flat palette texture.
    public static final String TEXTURE_FOLDER = "textures/entity/parts/" + name + "/";

    public static class Head extends BasePartsItemModel<AntaresItem.Head> {
        @Override
        protected String getTextureFolder() {
            return TEXTURE_FOLDER;
        }

        @Override
        public Identifier getModelResource(AntaresItem.Head animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, name + "head");
        }
    }

    public static class Body extends BasePartsItemModel<AntaresItem.Body> {
        @Override
        protected String getTextureFolder() {
            return TEXTURE_FOLDER;
        }

        @Override
        public Identifier getModelResource(AntaresItem.Body animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, name + "body");
        }
    }

    public static class Arm extends BasePartsItemModel<AntaresItem.Arm> {
        @Override
        protected String getTextureFolder() {
            return TEXTURE_FOLDER;
        }

        @Override
        public Identifier getModelResource(AntaresItem.Arm animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, name + "arm");
        }
    }

    public static class Legs extends BasePartsItemModel<AntaresItem.Legs> {
        @Override
        protected String getTextureFolder() {
            return TEXTURE_FOLDER;
        }

        @Override
        public Identifier getModelResource(AntaresItem.Legs animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, name + "legs");
        }
    }
}
