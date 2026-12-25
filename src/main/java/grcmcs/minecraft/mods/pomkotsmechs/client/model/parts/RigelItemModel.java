package grcmcs.minecraft.mods.pomkotsmechs.client.model.parts;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.RigelItem;
import net.minecraft.resources.Identifier;

public class RigelItemModel {
    public static String name = RigelItem.SERIES_NAME;
    // Rigel uses its own per-face painted atlas instead of the shared flat palette texture.
    public static final String TEXTURE_FOLDER = "textures/entity/parts/" + name + "/";

    public static class Head extends BasePartsItemModel<RigelItem.Head> {
        @Override
        protected String getTextureFolder() {
            return TEXTURE_FOLDER;
        }

        @Override
        public Identifier getModelResource(RigelItem.Head animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, name + "head");
        }
    }

    public static class Body extends BasePartsItemModel<RigelItem.Body> {
        @Override
        protected String getTextureFolder() {
            return TEXTURE_FOLDER;
        }

        @Override
        public Identifier getModelResource(RigelItem.Body animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, name + "body");
        }
    }

    public static class Arm extends BasePartsItemModel<RigelItem.Arm> {
        @Override
        protected String getTextureFolder() {
            return TEXTURE_FOLDER;
        }

        @Override
        public Identifier getModelResource(RigelItem.Arm animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, name + "arm");
        }
    }

    public static class Legs extends BasePartsItemModel<RigelItem.Legs> {
        @Override
        protected String getTextureFolder() {
            return TEXTURE_FOLDER;
        }

        @Override
        public Identifier getModelResource(RigelItem.Legs animatable) {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, name + "legs");
        }
    }
}
