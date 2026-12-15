package grcmcs.minecraft.mods.pomkotsmechs.entity;

/**
 * PORT-NOTE(26.3): Entity.noCulling was removed; renderers decide culling through
 * EntityRenderer.affectedByCulling(entity). Entities that set {@code noCulling = true} in 1.20.1
 * implement this interface instead, and the renderers skip frustum culling for them.
 */
public interface PomkotsNoCulling {
    default boolean isNoCulling() {
        return true;
    }
}
