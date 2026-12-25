package grcmcs.minecraft.mods.pomkotsmechs.client.model.parts;

import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.PomkotsGeoTickets;
import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.parts.CustomPaintTextures;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.BasePartsItem;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public abstract class BasePartsItemModel<T extends BasePartsItem> extends GeoModel<T> {
    public static List<String> BASE_COLORS = List.of("gray", "darkgray", "white", "red", "green", "lightgreen","blue", "orange", "rusty");
    public static Map<String, Integer> COLOR_INDEX_MAP;

    static {
        COLOR_INDEX_MAP = new HashMap<>();
        for (int i = 0; i < BASE_COLORS.size(); i++) {
            COLOR_INDEX_MAP.put(BASE_COLORS.get(i), i);
        }
    }

    /** Set on a texture colour that is not a preset index but a free RGB value in the low 24 bits. */
    public static final int CUSTOM_COLOR_FLAG = 0x1000000;

    public static boolean isCustomColor(int textureColor) {
        return (textureColor & CUSTOM_COLOR_FLAG) != 0;
    }

    public static int customColor(int rgb) {
        return CUSTOM_COLOR_FLAG | (rgb & 0xFFFFFF);
    }

    /** True for a preset index or a custom RGB value; anything else must not reach the entity. */
    public static boolean isValidTextureColor(int textureColor) {
        return (textureColor >= 0 && textureColor < BASE_COLORS.size())
                || (isCustomColor(textureColor) && (textureColor & ~(CUSTOM_COLOR_FLAG | 0xFFFFFF)) == 0);
    }

    /** Texture set for a texture colour: the preset's own, or the white one (repainted by CustomPaintTextures) for custom RGB. */
    public static String getColorName(int textureColor) {
        if (isCustomColor(textureColor)) {
            return "white";
        }
        return textureColor >= 0 && textureColor < BASE_COLORS.size() ? BASE_COLORS.get(textureColor) : "gray";
    }

    public static int getColorIndex(String colorName) {
        return COLOR_INDEX_MAP.get(colorName);
    }

    // PORT-NOTE(26.3): GeckoLib 5 resolves model/texture from the render state. The per-item choice is kept in the
    // 4.x form (getModelResource(T)/getTextureResource(T)) and captured into tickets during extraction, while the
    // static parent-entity context set by the mech renderer is still active.
    public abstract Identifier getModelResource(T animatable);

    @Override
    public void addAdditionalStateData(T animatable, @Nullable Object relatedObject, GeoRenderState renderState) {
        super.addAdditionalStateData(animatable, relatedObject, renderState);
        renderState.addGeckolibData(PomkotsGeoTickets.MODEL, getModelResource(animatable));
        renderState.addGeckolibData(PomkotsGeoTickets.TEXTURE, getTextureResource(animatable));
    }

    @Override
    public Identifier getModelResource(GeoRenderState renderState) {
        return renderState.getGeckolibData(PomkotsGeoTickets.MODEL);
    }

    @Override
    public Identifier getTextureResource(GeoRenderState renderState) {
        return renderState.getGeckolibData(PomkotsGeoTickets.TEXTURE);
    }

    @Override
    public Identifier getAnimationResource(T animatable) {
        return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "weapon");
    }

    /** Folder holding the per-colour textures (<color>.png, <color>_glowmask.png). Sets with their own atlas override this. */
    protected String getTextureFolder() {
        return "textures/entity/parts/";
    }

    public Identifier getTextureResource(T animatable) {
        if (animatable.getParentEntity() != null) {
            int textureColor = animatable.getParentEntity().getTextureColor();
            Identifier texture = Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, getTextureFolder() + getColorName(textureColor) + ".png");

            // client-only class: only touched while rendering a custom-painted mech
            return isCustomColor(textureColor) ? CustomPaintTextures.forColor(texture, textureColor) : texture;
        } else {
            return Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, getTextureFolder() + animatable.getDefaultColor() + ".png");
        }
    }
}
