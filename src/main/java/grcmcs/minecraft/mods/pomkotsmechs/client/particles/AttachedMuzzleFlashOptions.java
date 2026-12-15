package grcmcs.minecraft.mods.pomkotsmechs.client.particles;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.VarInt;
import net.minecraft.network.codec.StreamCodec;

public record AttachedMuzzleFlashOptions(
        int parentEntityId,
        int weaponPoint,
        float size,
        float localX,
        float localY,
        float localZ
) implements ParticleOptions {
    public static final int WEAPON_POINT_RIGHT_ARM = 0;
    public static final int WEAPON_POINT_LEFT_ARM = 1;
    public static final int WEAPON_POINT_RIGHT_SHOULDER = 2;
    public static final int WEAPON_POINT_LEFT_SHOULDER = 3;

    // PORT-NOTE(26.3): particle options are (de)serialised through a MapCodec (commands/JSON) and a StreamCodec (network);
    // the old Deserializer (fromCommand/fromNetwork), writeToNetwork and writeToString are gone. The wire format is unchanged.
    public static final MapCodec<AttachedMuzzleFlashOptions> CODEC =
            RecordCodecBuilder.mapCodec(instance ->
                    instance.group(
                            Codec.INT
                                    .fieldOf("parent_entity_id")
                                    .forGetter(
                                            AttachedMuzzleFlashOptions
                                                    ::parentEntityId
                                    ),
                            Codec.INT
                                    .fieldOf("weapon_point")
                                    .forGetter(
                                            AttachedMuzzleFlashOptions
                                                    ::weaponPoint
                                    ),
                            Codec.FLOAT
                                    .fieldOf("size")
                                    .forGetter(
                                            AttachedMuzzleFlashOptions
                                                    ::size
                                    ),
                            Codec.FLOAT
                                    .fieldOf("local_x")
                                    .forGetter(
                                            AttachedMuzzleFlashOptions
                                                    ::localX
                                    ),
                            Codec.FLOAT
                                    .fieldOf("local_y")
                                    .forGetter(
                                            AttachedMuzzleFlashOptions
                                                    ::localY
                                    ),
                            Codec.FLOAT
                                    .fieldOf("local_z")
                                    .forGetter(
                                            AttachedMuzzleFlashOptions
                                                    ::localZ
                                    )
                    ).apply(
                            instance,
                            AttachedMuzzleFlashOptions::new
                    )
            );

    public static final StreamCodec<ByteBuf, AttachedMuzzleFlashOptions> STREAM_CODEC = StreamCodec.of(
            (buf, options) -> {
                VarInt.write(buf, options.parentEntityId);
                VarInt.write(buf, options.weaponPoint);
                buf.writeFloat(options.size);
                buf.writeFloat(options.localX);
                buf.writeFloat(options.localY);
                buf.writeFloat(options.localZ);
            },
            buf -> new AttachedMuzzleFlashOptions(
                    VarInt.read(buf),
                    VarInt.read(buf),
                    buf.readFloat(),
                    buf.readFloat(),
                    buf.readFloat(),
                    buf.readFloat()
            )
    );

    @Override
    public ParticleType<?> getType() {
        return PomkotsMechs.MUZZLE_FLASH.get();
    }
}
