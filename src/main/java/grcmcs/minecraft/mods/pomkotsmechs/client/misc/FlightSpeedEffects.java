package grcmcs.minecraft.mods.pomkotsmechs.client.misc;

import grcmcs.minecraft.mods.pomkotsmechs.client.hud.HudPipelines;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.Pmvc01Entity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;

/** Lightweight, deterministic flight-speed feedback. No particles or post-processing. */
public final class FlightSpeedEffects {
    private static final int LINE_COUNT = 72;
    private static float boostBlend;
    private static long lastFrameNanos;
    private static float flightBlend;
    private static float verticalDodgeBlend;
    private static long lastHudFrameNanos;
    private static final HudPipelines.Vertices VERTICES = new HudPipelines.Vertices();
    // Everything about a streak that depends on its index only
    private static final float[] DIR_X = new float[LINE_COUNT];
    private static final float[] DIR_Y = new float[LINE_COUNT];
    private static final float[] SPEED = new float[LINE_COUNT];
    private static final float[] PHASE = new float[LINE_COUNT];
    private static final float[] LENGTH = new float[LINE_COUNT];
    private static final float[] STRENGTH = new float[LINE_COUNT];
    private static final float[] WIDTH = new float[LINE_COUNT];
    private static final boolean[] LIGHT = new boolean[LINE_COUNT];

    static {
        for (int i = 0; i < LINE_COUNT; i++) {
            double angle = (i + hash(i * 19 + 7) * 0.75D) * Math.PI * 2.0D / LINE_COUNT;
            DIR_X[i] = (float) Math.cos(angle);
            DIR_Y[i] = (float) Math.sin(angle);
            // Keep geometry and speed independent of boostBlend: changing a multiplier of
            // absolute time here caused every streak to jump during acceleration.
            SPEED[i] = 0.065F + hash(i * 29 + 5) * 0.020F;
            PHASE[i] = hash(i * 37 + 11);
            LENGTH[i] = 0.3F + hash(i * 13 + 3) * 0.50F;
            STRENGTH[i] = 0.55F + hash(i * 43 + 23) * 0.85F;
            WIDTH[i] = 2.0F + hash(i * 53 + 19) * 2.0F;
            LIGHT[i] = hash(i * 47 + 21) > 0.48F;
        }
    }

    private FlightSpeedEffects() {}

    public static float boostBlend() {
        Minecraft minecraft = Minecraft.getInstance();
        long now = System.nanoTime();
        float elapsed = lastFrameNanos == 0 ? 0 : Mth.clamp((now - lastFrameNanos) / 1_000_000_000.0F, 0, 0.1F);
        lastFrameNanos = now;
        boolean boosting = minecraft.player != null
                && minecraft.player.getVehicle() instanceof Pmvc01Entity mech
                && mech.isFlightMode() && mech.isFlightSuperBoost();
        boostBlend = Mth.lerp(Math.min(1.0F, elapsed * 5.0F), boostBlend, boosting ? 1.0F : 0.0F);
        return boostBlend;
    }

    public static void render(GuiGraphicsExtractor graphics, Pmvc01Entity mech, float partialTick) {
        long now = System.nanoTime();
        float elapsed = lastHudFrameNanos == 0 ? 0.0F
                : Mth.clamp((now - lastHudFrameNanos) / 1_000_000_000.0F, 0.0F, 0.1F);
        lastHudFrameNanos = now;
        boolean flying = mech != null && mech.isFlightMode();
        flightBlend = Mth.lerp(Math.min(1.0F, elapsed * 4.0F), flightBlend, flying ? 1.0F : 0.0F);
        // A vertical flip briefly contradicts the forward-flow perspective. Dim the
        // streaks during it, then let them return smoothly instead of snapping.
        boolean verticalDodge = flying && mech.isFlightVerticalEvasion();
        verticalDodgeBlend = Mth.lerp(Math.min(1.0F, elapsed * 10.0F),
                verticalDodgeBlend, verticalDodge ? 1.0F : 0.0F);
        if (flightBlend < 0.005F) return;
        float boost = boostBlend();
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        float time = Minecraft.getInstance().level.getGameTime() + partialTick;
        float centerX = width * 0.5F;
        float centerY = height * 0.5F;
        // PORT-NOTE(26.3): Tesselator + RenderSystem state became one GUI element (translucent POSITION_COLOR quads, no cull).
        HudPipelines.Vertices buffer = VERTICES;
        for (int i = 0; i < LINE_COUNT; i++) {
            float dirX = DIR_X[i];
            float dirY = DIR_Y[i];
            float edgeX = dirX * width * 0.58F;
            float edgeY = dirY * height * 0.65F;
            float progress = (time * SPEED[i] + PHASE[i]) % 1.0F;
            float start = 0.12F + progress * 0.84F;
            float end = Math.min(1.15F, start + LENGTH[i]);
            float x0 = centerX + edgeX * start;
            float y0 = centerY + edgeY * start;
            float x1 = centerX + edgeX * end;
            float y1 = centerY + edgeY * end;
            // Reserve every third angular lane for boost, rather than a contiguous
            // range of indices that leaves one sector empty during normal flight.
            float visibility = (i % 3 == 0 ? boost * 0.85F : 1.0F)
                    * flightBlend * (1.0F - verticalDodgeBlend * 0.82F);
            float outerWeight = Mth.square(Mth.clamp((end - 0.08F) / 0.78F, 0.0F, 1.0F));
            int alpha = Mth.clamp((int) ((0.015F + outerWeight * (0.105F + boost * 0.025F))
                    * visibility * STRENGTH[i] * 255.0F), 0, 255);
            if (alpha == 0) continue;
            boolean light = LIGHT[i];
            int red = light ? 213 : 52;
            int green = light ? 227 : 74;
            int blue = light ? 235 : 88;
            float widthStart = 0.4F + start * 0.7F;
            float widthEnd = 1.0F + end * WIDTH[i];
            float midX = Mth.lerp(0.72F, x0, x1);
            float midY = Mth.lerp(0.72F, y0, y1);
            float midWidth = Mth.lerp(0.72F, widthStart, widthEnd);
            // Two tapered layers per streak; four quads total, submitted in one batch.
            // Each streak is independently light or dark, not an identical paired outline.
            for (int layer = 0; layer < 2; layer++) {
                float spread = layer == 0 ? 2.0F : 1.0F;
                int layerAlpha = layer == 0 ? alpha / 3 : alpha;
                ribbon(buffer, x0, y0, midX, midY, dirX, dirY,
                        widthStart * spread, midWidth * spread,
                        red, green, blue, 0, layerAlpha);
                ribbon(buffer, midX, midY, x1, y1, dirX, dirY,
                        midWidth * spread, widthEnd * spread,
                        red, green, blue, layerAlpha, 0);
            }
        }
        buffer.submit(graphics, HudPipelines.GUI_QUADS_NO_CULL);
    }

    private static void ribbon(HudPipelines.Vertices buffer,
                               float x0, float y0, float x1, float y1,
                               float dirX, float dirY, float width0, float width1,
                               int red, int green, int blue, int alpha0, int alpha1) {
        float nx = -dirY;
        float ny = dirX;
        buffer.add(x0 + nx * width0, y0 + ny * width0, red, green, blue, alpha0);
        buffer.add(x0 - nx * width0, y0 - ny * width0, red, green, blue, alpha0);
        buffer.add(x1 - nx * width1, y1 - ny * width1, red, green, blue, alpha1);
        buffer.add(x1 + nx * width1, y1 + ny * width1, red, green, blue, alpha1);
    }

    private static float hash(int value) {
        int bits = value * 0x45d9f3b;
        bits ^= bits >>> 16;
        return (bits & 0xffff) / 65535.0F;
    }
}
