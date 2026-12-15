package grcmcs.minecraft.mods.pomkotsmechs.client.renderer.cockpit;

import com.geckolib.constant.DataTickets;
import com.geckolib.renderer.GeoObjectRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.layer.GeoRenderLayer;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.cockpit.CockpitHudAnimatable;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.cockpit.CockpitHudModel;

public class CockpitHudRenderer extends GeoObjectRenderer<CockpitHudAnimatable, Void, GeoRenderState> {
    private CockpitHudModel model;
    private CockpitHudAnimatable animatable;

    public CockpitHudRenderer(CockpitHudModel model) {
        super(model);
        this.model = model;
    }

    public GeoObjectRenderer<CockpitHudAnimatable, Void, GeoRenderState> addRenderLayer(GeoRenderLayer<CockpitHudAnimatable, Void, GeoRenderState> renderLayer) {
        this.renderLayers.addLayer(renderLayer);

        return this;
    }

    // PORT-NOTE(26.3): replaces CockpitHudAnimatable.getTick() == 0 (animation clock frozen at t=0).
    @Override
    public void addRenderData(CockpitHudAnimatable animatable, Void relatedObject, GeoRenderState renderState, float partialTick) {
        renderState.addGeckolibData(DataTickets.TICK, 0d);
    }
}
