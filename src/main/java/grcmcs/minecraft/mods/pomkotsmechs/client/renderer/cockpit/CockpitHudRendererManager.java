package grcmcs.minecraft.mods.pomkotsmechs.client.renderer.cockpit;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.datafixers.util.Pair;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.cockpit.CockpitHudAnimatable;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.cockpit.CockpitHudModel;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.PomkotsVehicleBase;
import grcmcs.minecraft.mods.pomkotsmechs.util.Utils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.player.Player;

public class CockpitHudRendererManager {
    private static Pair<CockpitHudAnimatable, CockpitHudRenderer> pitDefault = new Pair<>(new CockpitHudAnimatable(), new CockpitHudRenderer(new CockpitHudModel()));

    /**
     * PORT-NOTE(26.3): MultiBufferSource is gone; callers (PlayerRendererMixin/ItemRendererMixin equivalents) must pass the
     * SubmitNodeCollector and CameraRenderState of their render pass. The light value stays hard-coded to 130 as in 1.20.1.
     */
    public static void renderCockpit(PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera, int light, PomkotsVehicleBase vehicle, Player player) {
        if (Utils.shouldRenderCockpit(vehicle)) {
            float partialTick = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
            pitDefault.getSecond().performRenderPass(pitDefault.getFirst(), null, poseStack, collector, camera, 130, partialTick);
        }
    }
}
