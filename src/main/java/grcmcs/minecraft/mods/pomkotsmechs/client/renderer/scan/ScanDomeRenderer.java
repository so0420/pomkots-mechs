package grcmcs.minecraft.mods.pomkotsmechs.client.renderer.scan;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;

public final class ScanDomeRenderer {

    private static final int LATITUDE_SEGMENTS = 24;
    private static final int LONGITUDE_SEGMENTS = 48;

    // Sine and cosine of every segment border; the last longitude is not exactly the first one.
    private static final double[] SIN_LATITUDE = new double[LATITUDE_SEGMENTS + 1];
    private static final double[] COS_LATITUDE = new double[LATITUDE_SEGMENTS + 1];
    private static final double[] SIN_LONGITUDE = new double[LONGITUDE_SEGMENTS + 1];
    private static final double[] COS_LONGITUDE = new double[LONGITUDE_SEGMENTS + 1];

    static {
        for (int i = 0; i <= LATITUDE_SEGMENTS; i++) {
            double theta =
                    -Math.PI / 2.0D
                            + Math.PI * i
                            / LATITUDE_SEGMENTS;

            SIN_LATITUDE[i] = Math.sin(theta);
            COS_LATITUDE[i] = Math.cos(theta);
        }

        for (int i = 0; i <= LONGITUDE_SEGMENTS; i++) {
            double phi =
                    Math.PI * 2.0D * i
                            / LONGITUDE_SEGMENTS;

            SIN_LONGITUDE[i] = Math.sin(phi);
            COS_LONGITUDE[i] = Math.cos(phi);
        }
    }

    private ScanDomeRenderer() {
    }

    public static void render(
            PoseStack poseStack,
            SubmitNodeCollector collector,
            float radius,
            float alphaMultiplier
    ) {
        if (radius <= 0.01F
                || alphaMultiplier <= 0.001F) {
            return;
        }

        collector.submitCustomGeometry(
                poseStack,
                ScanRenderTypes.SCAN_DOME,
                (pose, consumer) -> renderSphere(consumer, pose, radius, alphaMultiplier)
        );
    }

    private static void renderSphere(
            VertexConsumer consumer,
            PoseStack.Pose matrix,
            float radius,
            float alphaMultiplier
    ) {
        float red = 0.10F;
        float green = 1.00F;
        float blue = 0.30F;

        float baseAlpha = 0.40F;
        float alpha = baseAlpha * alphaMultiplier;

        for (int latitude = 0;
             latitude < LATITUDE_SEGMENTS;
             latitude++) {

            for (int longitude = 0;
                 longitude < LONGITUDE_SEGMENTS;
                 longitude++) {

                addSphereVertex(
                        consumer,
                        matrix,
                        radius,
                        latitude,
                        longitude,
                        red,
                        green,
                        blue,
                        alpha
                );

                addSphereVertex(
                        consumer,
                        matrix,
                        radius,
                        latitude + 1,
                        longitude,
                        red,
                        green,
                        blue,
                        alpha
                );

                addSphereVertex(
                        consumer,
                        matrix,
                        radius,
                        latitude + 1,
                        longitude + 1,
                        red,
                        green,
                        blue,
                        alpha
                );

                addSphereVertex(
                        consumer,
                        matrix,
                        radius,
                        latitude,
                        longitude + 1,
                        red,
                        green,
                        blue,
                        alpha
                );
            }
        }
    }

    private static void addSphereVertex(
            VertexConsumer consumer,
            PoseStack.Pose matrix,
            float radius,
            int latitude,
            int longitude,
            float red,
            float green,
            float blue,
            float alpha
    ) {
        double cosLatitude = COS_LATITUDE[latitude];

        float x = (float) (
                radius
                        * cosLatitude
                        * COS_LONGITUDE[longitude]
        );

        float y = (float) (
                radius
                        * SIN_LATITUDE[latitude]
        );

        float z = (float) (
                radius
                        * cosLatitude
                        * SIN_LONGITUDE[longitude]
        );

        consumer.addVertex(matrix, x, y, z)
                .setColor(red, green, blue, alpha);
    }
}