package grcmcs.minecraft.mods.pomkotsmechs.client.hud;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

/**
 * PORT-NOTE(26.3): the radio PLAYER_MODEL portrait used to be drawn straight into the HUD with
 * {@code model.renderToBuffer(..., RenderType.entityTranslucent(texture))}. 3D content in the GUI now goes through a
 * picture-in-picture renderer; this one reproduces the old pose (centre of the 64 x 64 portrait, scale (s, s, -s), yaw
 * about Y) and poses the model parts right before submitting them.
 */
public class RadioPlayerPortraitRenderer extends PictureInPictureRenderer<RadioPlayerPortraitRenderer.State> {

    public record State(
            PlayerModel model,
            Identifier texture,
            float yaw,
            float pitch,
            float alpha,
            int x0,
            int y0,
            int x1,
            int y1,
            float scale,
            @Nullable ScreenRectangle scissorArea,
            @Nullable ScreenRectangle bounds
    ) implements PictureInPictureRenderState {
        public State(PlayerModel model, Identifier texture, float yaw, float pitch, float alpha,
                     int x0, int y0, int x1, int y1, float scale, @Nullable ScreenRectangle scissorArea) {
            this(model, texture, yaw, pitch, alpha, x0, y0, x1, y1, scale, scissorArea,
                    PictureInPictureRenderState.getBounds(x0, y0, x1, y1, scissorArea));
        }
    }

    @Override
    public Class<State> getRenderStateClass() {
        return State.class;
    }

    @Override
    protected void renderToTexture(State state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector) {
        // PORT-NOTE(26.3): 1.20.1 replaced the inventory lights with two custom directions through
        // RenderSystem.setShaderLights; 26.3 only offers the fixed Lighting entries, so ENTITY_IN_UI is used.
        Minecraft.getInstance().gameRenderer.lighting().setupFor(Lighting.Entry.ENTITY_IN_UI);
        PlayerModel model = state.model();
        resetPlayerModel(model);
        model.head.xRot = state.pitch() * Mth.DEG_TO_RAD;
        // PORT-NOTE(26.3): the hat is a child of the head now, so the old hat.copyFrom(head) is implied (copying would
        // rotate it twice).
        model.leftArm.zRot = -0.08F;
        model.rightArm.zRot = 0.08F;
        model.leftLeg.visible = false;
        model.rightLeg.visible = false;

        poseStack.rotateDegrees(Axis.YP, state.yaw());
        submitNodeCollector.submitModelPart(model.root(), poseStack, RenderTypes.entityTranslucent(state.texture()),
                15728880, OverlayTexture.NO_OVERLAY, null, ARGB.white(state.alpha()), 0);
    }

    private static void resetPlayerModel(PlayerModel model) {
        model.resetPose();
        for (ModelPart part : model.allParts()) {
            part.visible = true;
        }
    }

    @Override
    protected float getTranslateY(int height, int guiScale) {
        // the old pose was centred on the portrait
        return height / 2.0F;
    }

    @Override
    protected String getTextureLabel() {
        return "pomkotsmechs radio portrait";
    }
}
