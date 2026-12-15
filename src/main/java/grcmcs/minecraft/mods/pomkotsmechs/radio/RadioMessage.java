package grcmcs.minecraft.mods.pomkotsmechs.radio;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

public record RadioMessage(
        Identifier id,
        Component speaker,
        RadioPortrait portrait,
        List<RadioText> texts
) {
    public static final int MAX_TEXTS = 64;

    public RadioMessage {
        texts = List.copyOf(texts);
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeIdentifier(id);
        // PORT-NOTE(26.3): writeComponent/writeCollection were removed; the context-free component codec and a
        // VarInt-prefixed list keep the 1.20.1 wire layout semantics.
        ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.encode(buf, speaker);
        portrait.write(buf);
        buf.writeVarInt(texts.size());
        for (RadioText text : texts) {
            text.write(buf);
        }
    }

    public static RadioMessage read(FriendlyByteBuf buf) {
        Identifier id = buf.readIdentifier();
        Component speaker = ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.decode(buf);
        RadioPortrait portrait = RadioPortrait.read(buf);
        int count = buf.readVarInt();
        List<RadioText> texts = new ArrayList<>(Math.min(count, MAX_TEXTS + 1));
        for (int i = 0; i < count; i++) {
            texts.add(RadioText.read(buf));
        }
        if (texts.isEmpty() || texts.size() > MAX_TEXTS) {
            throw new IllegalArgumentException("Invalid radio text count: " + texts.size());
        }
        return new RadioMessage(id, speaker, portrait, texts);
    }
}
