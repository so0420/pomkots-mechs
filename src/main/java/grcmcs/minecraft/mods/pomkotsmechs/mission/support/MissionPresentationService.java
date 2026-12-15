package grcmcs.minecraft.mods.pomkotsmechs.mission.support;

import grcmcs.minecraft.mods.pomkotsmechs.platform.NetworkManager;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;

// PORT-NOTE(26.3): FriendlyByteBuf.writeComponent was removed; components are written with
// ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC (client decodes with the same codec or TRUSTED_STREAM_CODEC).
public final class MissionPresentationService {
    private MissionPresentationService() { }

    public static void show(Collection<ServerPlayer> players, String style, Component title,
                            Component message, int durationTicks) {
        for (ServerPlayer player : players) {
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            buf.writeUtf(style);
            ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.encode(buf, title);
            ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.encode(buf, message);
            buf.writeVarInt(Math.max(1, durationTicks));
            NetworkManager.sendToPlayer(player, PomkotsMechs.id(PomkotsMechs.PACKET_MISSION_PRESENTATION), buf);
        }
    }

    public static void objective(ServerPlayer player, Component mission, Component stage,
                                 Component objective, Component progress, int remainingTicks) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeBoolean(true);
        ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.encode(buf, mission);
        ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.encode(buf, stage);
        ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.encode(buf, objective);
        ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.encode(buf, progress);
        buf.writeVarInt(remainingTicks + 1);
        NetworkManager.sendToPlayer(player, PomkotsMechs.id(PomkotsMechs.PACKET_MISSION_OBJECTIVE), buf);
    }

    public static void clearObjective(ServerPlayer player) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeBoolean(false);
        NetworkManager.sendToPlayer(player, PomkotsMechs.id(PomkotsMechs.PACKET_MISSION_OBJECTIVE), buf);
    }
}
