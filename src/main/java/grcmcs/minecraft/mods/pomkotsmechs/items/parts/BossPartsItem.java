package grcmcs.minecraft.mods.pomkotsmechs.items.parts;

import com.geckolib.animatable.manager.AnimatableManager;
import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.parts.BossPartsItemRenderer;
import net.minecraft.world.phys.Vec3;

/** Parts made from the PMB09-PMB13 bosses. All sets share these classes; scripts/mechgen/parts.py writes the models. */
public class BossPartsItem {
    public enum Series {
        PMB09("pmb09", "pmb09", "gray", new Vec3(0, -23.5, -18)),
        PMB10("pmb10", "pmb10", "green", Vec3.ZERO),
        PMB11("pmb11", "pmb11", "rusty", Vec3.ZERO),
        PMB12("pmb12", "pmb12", "darkgray", Vec3.ZERO),
        PMB12MK2("pmb12mk2", "pmb12", "darkgray", Vec3.ZERO),
        PMB13("pmb13", "pmb13", "red", Vec3.ZERO);

        public final String id;
        /** Texture folder below textures/entity/parts. */
        public final String textures;
        /** Colour that shows the boss's own paint. */
        public final String color;
        /** Where the torso carries the head, in model pixels from the usual neck. */
        public final Vec3 headOffset;

        Series(String id, String textures, String color, Vec3 headOffset) {
            this.id = id;
            this.textures = textures;
            this.color = color;
            this.headOffset = headOffset;
        }

        public String textureFolder() {
            return "textures/entity/parts/" + textures + "/";
        }
    }

    public static class Head extends BasePartsItem.Head {
        private final Series series;

        public Head(Properties properties, Series series) {
            super(properties);
            this.series = series;
        }

        @Override
        public Object newRenderer() {
            return new BossPartsItemRenderer.Head<>(series);
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        }

        @Override
        public String getPartsSeriesName() {
            return series.id;
        }

        @Override
        public String getDefaultColor() {
            return series.color;
        }

        @Override
        public boolean isFullCovered() {
            return true;
        }
    }

    public static class Body extends BasePartsItem.Body {
        private final Series series;

        public Body(Properties properties, Series series) {
            super(properties);
            this.series = series;
        }

        @Override
        public Object newRenderer() {
            return new BossPartsItemRenderer.Body<>(series);
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        }

        @Override
        public String getPartsSeriesName() {
            return series.id;
        }

        @Override
        public String getDefaultColor() {
            return series.color;
        }

        @Override
        public Vec3 getHeadOffset() {
            return series.headOffset;
        }

        /** With a flight unit the whole mech folds into an aircraft around this torso. */
        public boolean isJet() {
            return series == Series.PMB13;
        }
    }

    public static class Arm extends BasePartsItem.Arm {
        private final Series series;

        public Arm(Properties properties, Series series) {
            super(properties);
            this.series = series;
        }

        @Override
        public Object newRenderer() {
            return new BossPartsItemRenderer.Arm<>(series);
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        }

        @Override
        public String getPartsSeriesName() {
            return series.id;
        }

        @Override
        public String getDefaultColor() {
            return series.color;
        }
    }

    public static class Legs extends BasePartsItem.Legs {
        private final Series series;

        public Legs(Properties properties, Series series) {
            super(properties);
            this.series = series;
        }

        @Override
        public Object newRenderer() {
            return new BossPartsItemRenderer.Legs<>(series);
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        }

        @Override
        public String getPartsSeriesName() {
            return series.id;
        }

        @Override
        public String getDefaultColor() {
            return series.color;
        }
    }
}
