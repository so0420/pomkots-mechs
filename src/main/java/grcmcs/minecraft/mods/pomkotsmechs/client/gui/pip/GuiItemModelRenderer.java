package grcmcs.minecraft.mods.pomkotsmechs.client.gui.pip;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.jspecify.annotations.Nullable;

/**
 * PORT-NOTE(26.3): 1.20.1 drew 3D item models straight into the GUI with {@code ItemRenderer.render/renderStatic} and a
 * custom pose (MechWorkbenchScreen part cards, PartsWorkbenchScreen preview). 3D content in the GUI now goes through a
 * picture-in-picture renderer. {@link State#transform()} is the old pose relative to the old translate point, in 1.20.1
 * GUI space; the texture box is centred on that point.
 * Must be registered at client init: {@code PictureInPictureRendererRegistry.register(ctx -> new GuiItemModelRenderer())}.
 */
public class GuiItemModelRenderer extends PictureInPictureRenderer<GuiItemModelRenderer.State> {

    public record State(
            ItemStackRenderState itemState,
            Matrix4f transform,
            Lighting.Entry lighting,
            int x0,
            int y0,
            int x1,
            int y1,
            float scale,
            @Nullable ScreenRectangle scissorArea,
            @Nullable ScreenRectangle bounds
    ) implements PictureInPictureRenderState {
        public State(ItemStackRenderState itemState, Matrix4f transform, Lighting.Entry lighting,
                     int x0, int y0, int x1, int y1, float scale, @Nullable ScreenRectangle scissorArea) {
            this(itemState, transform, lighting, x0, y0, x1, y1, scale, scissorArea,
                    PictureInPictureRenderState.getBounds(x0, y0, x1, y1, scissorArea));
        }
    }

    /**
     * Adds an item model drawn with {@code transform} around the GUI point (centerX, centerY) (in the current pose).
     * halfExtent is the half size of the texture box; 1.20.1 did not clip, so callers pick a box larger than the model.
     */
    public static void submit(GuiGraphicsExtractor graphics, ItemStack stack, ItemDisplayContext displayContext,
                              @Nullable Level level, int seed, Matrix4f transform, Lighting.Entry lighting,
                              float centerX, float centerY, int halfExtent) {
        if (stack.isEmpty()) {
            return;
        }

        ItemStackRenderState itemState = new ItemStackRenderState();
        Minecraft.getInstance().getItemModelResolver().updateForTopItem(itemState, stack, displayContext, level, null, seed);

        Vector2f center = graphics.pose().transformPosition(new Vector2f(centerX, centerY));
        int cx = (int) Math.floor(center.x);
        int cy = (int) Math.floor(center.y);
        Matrix4f pose = new Matrix4f().translation(center.x - cx, center.y - cy, 0.0F).mul(transform);

        graphics.guiRenderState.addPicturesInPictureState(new State(itemState, pose, lighting,
                cx - halfExtent, cy - halfExtent, cx + halfExtent, cy + halfExtent, 1.0F, graphics.scissorStack.peek()));
    }

    @Override
    public Class<State> getRenderStateClass() {
        return State.class;
    }

    @Override
    protected void renderToTexture(State state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector) {
        Minecraft.getInstance().gameRenderer.lighting().setupFor(state.lighting());
        // the picture-in-picture base pose is scale(s, s, -s); undo the z flip so the transform is in 1.20.1 GUI space
        poseStack.scale(1.0F, 1.0F, -1.0F);
        poseStack.mulPose(state.transform());
        state.itemState().submit(poseStack, submitNodeCollector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
    }

    @Override
    protected float getTranslateY(int height, int guiScale) {
        // the old pose was centred on the translate point
        return height / 2.0F;
    }

    @Override
    protected String getTextureLabel() {
        return "pomkotsmechs item model";
    }
}
