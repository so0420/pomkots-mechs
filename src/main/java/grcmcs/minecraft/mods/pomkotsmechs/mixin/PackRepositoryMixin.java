package grcmcs.minecraft.mods.pomkotsmechs.mixin;

import com.google.common.collect.ImmutableMap;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.misc.EncryptedPackResources;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackMetadataResources;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.PackSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

@Mixin(PackRepository.class)
public abstract class PackRepositoryMixin {
    @Inject(
            method = "discoverAvailable",
            at = @At("RETURN"),
            cancellable = true
    )
    private void wrapModPacks(CallbackInfoReturnable<Map<String, Pack>> cir) {
        Map<String, Pack> original = cir.getReturnValue();
        Map<String, Pack> modified = new HashMap<>(original);

        modified.replaceAll((id, pack) -> {
            if (!id.contains(PomkotsMechs.MODID)) return pack;

            // PORT-NOTE(26.3): (not listed in pomkotsmechs.mixins.json, as before) Pack.readMetaAndCreate now takes a
            // PackLocationInfo, a two-method ResourcesSupplier and a PackSelectionConfig; same id/title/required/TOP/BUILT_IN.
            Pack wrapped = Pack.readMetaAndCreate(
                    new PackLocationInfo(pack.getId(), pack.getTitle(), PackSource.BUILT_IN, Optional.empty()),
                    new Pack.ResourcesSupplier() {
                        @Override
                        public PackMetadataResources openMetadata(PackLocationInfo location) {
                            return open(location);
                        }

                        @Override
                        public Stream<PackResources> openResources(PackLocationInfo location, Pack.Metadata metadata) {
                            return Stream.of(open(location));
                        }

                        private PackResources open(PackLocationInfo location) {
                            return new EncryptedPackResources(
                                    new PathPackResources(location, PomkotsMechs.getModRootPath())
                            );
                        }
                    },
                    PackType.CLIENT_RESOURCES,
                    new PackSelectionConfig(true, Pack.Position.TOP, false)
            );
            return wrapped != null ? wrapped : pack;
        });

        cir.setReturnValue(ImmutableMap.copyOf(modified));
    }
}
