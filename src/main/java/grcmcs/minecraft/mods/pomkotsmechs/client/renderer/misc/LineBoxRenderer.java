package grcmcs.minecraft.mods.pomkotsmechs.client.renderer.misc;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.AABB;

/**
 * PORT-NOTE(26.3): LevelRenderer.renderLineBox no longer exists. This reproduces the 1.20.1 single-colour overload
 * (same 12 edges and normals); the line width that used to come from the render type is now a vertex attribute.
 */
public final class LineBoxRenderer {
    private LineBoxRenderer() {
    }

    /** Width 1.20.1 RenderType.lines() used (LineStateShard(empty) = window-dependent width). */
    public static float defaultLineWidth() {
        return Minecraft.getInstance().gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;
    }

    public static void renderLineBox(PoseStack.Pose pose, VertexConsumer consumer, AABB box,
                                     float red, float green, float blue, float alpha, float lineWidth) {
        float x0 = (float) box.minX;
        float y0 = (float) box.minY;
        float z0 = (float) box.minZ;
        float x1 = (float) box.maxX;
        float y1 = (float) box.maxY;
        float z1 = (float) box.maxZ;
        line(pose, consumer, x0, y0, z0, x1, y0, z0, 1, 0, 0, red, green, blue, alpha, lineWidth);
        line(pose, consumer, x0, y0, z0, x0, y1, z0, 0, 1, 0, red, green, blue, alpha, lineWidth);
        line(pose, consumer, x0, y0, z0, x0, y0, z1, 0, 0, 1, red, green, blue, alpha, lineWidth);
        line(pose, consumer, x1, y0, z0, x1, y1, z0, 0, 1, 0, red, green, blue, alpha, lineWidth);
        line(pose, consumer, x1, y1, z0, x0, y1, z0, -1, 0, 0, red, green, blue, alpha, lineWidth);
        line(pose, consumer, x0, y1, z0, x0, y1, z1, 0, 0, 1, red, green, blue, alpha, lineWidth);
        line(pose, consumer, x0, y1, z1, x0, y0, z1, 0, -1, 0, red, green, blue, alpha, lineWidth);
        line(pose, consumer, x0, y0, z1, x1, y0, z1, 1, 0, 0, red, green, blue, alpha, lineWidth);
        line(pose, consumer, x1, y0, z1, x1, y0, z0, 0, 0, -1, red, green, blue, alpha, lineWidth);
        line(pose, consumer, x0, y1, z1, x1, y1, z1, 1, 0, 0, red, green, blue, alpha, lineWidth);
        line(pose, consumer, x1, y0, z1, x1, y1, z1, 0, 1, 0, red, green, blue, alpha, lineWidth);
        line(pose, consumer, x1, y1, z0, x1, y1, z1, 0, 0, 1, red, green, blue, alpha, lineWidth);
    }

    private static void line(PoseStack.Pose pose, VertexConsumer consumer,
                             float xa, float ya, float za, float xb, float yb, float zb,
                             float nx, float ny, float nz,
                             float red, float green, float blue, float alpha, float lineWidth) {
        consumer.addVertex(pose, xa, ya, za).setColor(red, green, blue, alpha).setNormal(pose, nx, ny, nz).setLineWidth(lineWidth);
        consumer.addVertex(pose, xb, yb, zb).setColor(red, green, blue, alpha).setNormal(pose, nx, ny, nz).setLineWidth(lineWidth);
    }
}
