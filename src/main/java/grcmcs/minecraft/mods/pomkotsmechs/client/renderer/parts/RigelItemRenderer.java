package grcmcs.minecraft.mods.pomkotsmechs.client.renderer.parts;

import grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.RigelItemModel;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.RigelItem;

public class RigelItemRenderer {
    public static class Head extends BasePartsItemRenderer.Head<RigelItem.Head> {
        public Head() {
            super(new RigelItemModel.Head());
        }
    }

    public static class Body extends BasePartsItemRenderer.Body<RigelItem.Body> {
        public Body() {
            super(new RigelItemModel.Body());
        }
    }

    public static class Arm extends BasePartsItemRenderer.Arm<RigelItem.Arm> {
        public Arm() { super(new RigelItemModel.Arm()); }
    }

    public static class Legs extends BasePartsItemRenderer.Legs<RigelItem.Legs> {
        public Legs() {
            super(new RigelItemModel.Legs());
        }
    }
}
