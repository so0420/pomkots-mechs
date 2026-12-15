package grcmcs.minecraft.mods.pomkotsmechs.radio;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;

public record RadioText(Component text, int durationTicks) {
    public static final int DEFAULT_DURATION = 80;
    public static final int MIN_DURATION = 20;
    public static final int MAX_DURATION = 1200;

    public void write(FriendlyByteBuf buf) {
        ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.encode(buf, text);
        buf.writeVarInt(durationTicks);
    }

    public static RadioText read(FriendlyByteBuf buf) {
        return new RadioText(ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.decode(buf), buf.readVarInt());
    }
}
