package grcmcs.minecraft.mods.pomkotsmechs.platform;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Path;

/** Replacement for Architectury's Platform (26.3 port, Fabric only). */
public final class Platform {
    private Platform() {}

    public static boolean isFabric() { return true; }

    public static boolean isForge() { return false; }

    public static boolean isModLoaded(String id) { return FabricLoader.getInstance().isModLoaded(id); }

    public static Path getConfigFolder() { return FabricLoader.getInstance().getConfigDir(); }

    public static Path getGameFolder() { return FabricLoader.getInstance().getGameDir(); }

    public static Env getEnvironment() {
        return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT ? Env.CLIENT : Env.SERVER;
    }

    /** First root path of the mod's jar/dir (was Platform.getModRootPath(id)). */
    public static Path getModRootPath(String id) {
        return FabricLoader.getInstance().getModContainer(id).orElseThrow().getRootPaths().get(0);
    }
}
