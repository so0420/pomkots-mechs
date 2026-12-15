package grcmcs.minecraft.mods.pomkotsmechs.port;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityDataRegistry;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.syncher.EntityDataSerializer;

import java.util.Optional;
import java.util.UUID;

/**
 * 26.3 port: mod entity data serializers (guide common.md §3.1). EntityDataSerializers.OPTIONAL_UUID was removed.
 * Registered once from the static initializer; call {@link #init()} early in mod init so client and server
 * register it before registry sync.
 */
public final class PomkotsSerializers {
    public static final EntityDataSerializer<Optional<UUID>> OPTIONAL_UUID =
            EntityDataSerializer.forValueType(ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC));

    static {
        FabricEntityDataRegistry.register(PomkotsMechs.id("optional_uuid"), OPTIONAL_UUID);
    }

    private PomkotsSerializers() {
    }

    /** Forces class initialization (and therefore registration). */
    public static void init() {
    }
}
