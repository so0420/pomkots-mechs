package grcmcs.minecraft.mods.pomkotsmechs.client.renderer.parts;

import grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.AntaresItemModel;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.AntaresItem;

public class AntaresItemRenderer {
    public static class Head extends BasePartsItemRenderer.Head<AntaresItem.Head> {
        public Head() {
            super(new AntaresItemModel.Head());
        }
    }

    public static class Body extends BasePartsItemRenderer.Body<AntaresItem.Body> {
        public Body() {
            super(new AntaresItemModel.Body());
        }
    }

    public static class Arm extends BasePartsItemRenderer.Arm<AntaresItem.Arm> {
        public Arm() { super(new AntaresItemModel.Arm()); }
    }

    public static class Legs extends BasePartsItemRenderer.Legs<AntaresItem.Legs> {
        public Legs() {
            super(new AntaresItemModel.Legs());
        }
    }
}
