package grcmcs.minecraft.mods.pomkotsmechs.client.renderer.parts;

import com.geckolib.renderer.GeoItemRenderer.RenderData;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.BossPartsItemModel;
import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.PolyGlowLayer;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.BasePartsItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.BossPartsItem;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

/** Renderers of the parts made from the PMB09-PMB12 bosses. */
public class BossPartsItemRenderer {
    public static class Head<T extends BasePartsItem> extends BasePartsItemRenderer.Head<T> {
        public Head(BossPartsItem.Series series) {
            super(new BossPartsItemModel<>(series, "head"));
            withRenderLayer(new Lights<>(this, series));
        }
    }

    public static class Body<T extends BasePartsItem> extends BasePartsItemRenderer.Body<T> {
        private static final String[] TENTACLES = {"left_tu", "right_tu", "left_tm", "right_tm", "left_tl", "right_tl"};
        private final boolean tentacles;

        public Body(BossPartsItem.Series series) {
            super(new BossPartsItemModel<>(series, "body"));
            this.tentacles = series == BossPartsItem.Series.PMB12MK2;
            withRenderLayer(new Lights<>(this, series));
        }

        /** The tentacles of PMB12MK2 are bones of the torso; let them wave a little. */
        @Override
        public void adjustModelBonesForRender(RenderPassInfo<GeoRenderState> renderPassInfo, BoneSnapshots snapshots) {
            super.adjustModelBonesForRender(renderPassInfo, snapshots);
            if (!tentacles) {
                return;
            }
            double time = (Util.getMillis() % 1_000_000L) / 1000.0;
            for (int chain = 0; chain < TENTACLES.length; chain++) {
                for (int i = 0; i < 10; i++) {
                    double phase = chain * 1.7 - i * 0.45;
                    float pitch = (float) Math.sin(time * 1.6 + phase) * 0.045F;
                    float roll = (float) Math.sin(time * 1.1 + phase * 1.3) * 0.03F;
                    snapshots.ifPresent(TENTACLES[chain] + i, bone -> {
                        bone.setRotX(pitch);
                        bone.setRotZ(roll);
                    });
                }
            }
        }
    }

    public static class Arm<T extends BasePartsItem> extends BasePartsItemRenderer.Arm<T> {
        public Arm(BossPartsItem.Series series) {
            super(new BossPartsItemModel<>(series, "arm"));
            withRenderLayer(new Lights<>(this, series));
        }
    }

    public static class Legs<T extends BasePartsItem> extends BasePartsItemRenderer.Legs<T> {
        public Legs(BossPartsItem.Series series) {
            super(new BossPartsItemModel<>(series, "legs"));
            withRenderLayer(new Lights<>(this, series));
        }
    }

    public static class Weapon<T extends BasePartsItem.Weapon> extends BasePartsItemRenderer.Weapon<T> {
        public Weapon(BossPartsItem.Series series, String name, boolean sided, String animation) {
            super(new BossPartsItemModel<>(series, name, sided, animation));
            withRenderLayer(new Lights<>(this, series));
        }
    }

    /** The lights keep their colour whatever the mech is painted in, so one texture serves all. */
    private static class Lights<T extends BasePartsItem> extends PolyGlowLayer<T, RenderData, GeoRenderState> {
        private final Identifier texture;

        Lights(GeoRenderer<T, RenderData, GeoRenderState> renderer, BossPartsItem.Series series) {
            super(renderer);
            this.texture = PomkotsMechs.id(series.textureFolder() + "glow.png");
        }

        @Override
        protected RenderType getRenderType(GeoRenderState renderState) {
            return emissive(texture);
        }
    }
}
