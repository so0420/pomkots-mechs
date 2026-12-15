package grcmcs.minecraft.mods.pomkotsmechs.platform;

import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;

/**
 * Replacement for Architectury's NetworkManager (26.3 port, Fabric only).
 * Every packet id is a {@link RawPayload} type registered for both directions; handlers receive a
 * {@link RegistryFriendlyByteBuf} over the same bytes the sender wrote, so packet code stays as in 1.20.1.
 * Fabric runs play-payload handlers on the main thread; {@link PacketContext#queue} still schedules on it.
 */
public final class NetworkManager {
    public enum Side { S2C, C2S }

    @FunctionalInterface
    public interface NetworkReceiver {
        void receive(RegistryFriendlyByteBuf buf, PacketContext context);
    }

    public interface PacketContext {
        Player getPlayer();

        void queue(Runnable runnable);

        Env getEnvironment();

        RegistryAccess registryAccess();
    }

    private static final int MAX_S2C_SIZE = 8 * 1024 * 1024;
    private static final Map<Identifier, CustomPacketPayload.Type<RawPayload>> TYPES = new HashMap<>();

    private NetworkManager() {}

    /** Registers the payload type for both directions. Must be called during common init for every id. */
    public static synchronized CustomPacketPayload.Type<RawPayload> registerPayloadType(Identifier id) {
        return TYPES.computeIfAbsent(id, k -> {
            CustomPacketPayload.Type<RawPayload> type = new CustomPacketPayload.Type<>(k);
            PayloadTypeRegistry.serverboundPlay().register(type, RawPayload.codec(type));
            PayloadTypeRegistry.clientboundPlay().registerLarge(type, RawPayload.codec(type), MAX_S2C_SIZE);
            return type;
        });
    }

    static CustomPacketPayload.Type<RawPayload> type(Identifier id) {
        CustomPacketPayload.Type<RawPayload> t = TYPES.get(id);
        if (t == null) throw new IllegalStateException("Packet id not registered: " + id);
        return t;
    }

    public static void registerReceiver(Side side, Identifier id, NetworkReceiver receiver) {
        CustomPacketPayload.Type<RawPayload> type = registerPayloadType(id);
        if (side == Side.C2S) {
            ServerPlayNetworking.registerGlobalReceiver(type, (payload, ctx) -> {
                RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(payload.data()), ctx.server().registryAccess());
                receiver.receive(buf, new PacketContext() {
                    @Override public Player getPlayer() { return ctx.player(); }
                    @Override public void queue(Runnable runnable) { ctx.server().execute(runnable); }
                    @Override public Env getEnvironment() { return Env.SERVER; }
                    @Override public RegistryAccess registryAccess() { return ctx.server().registryAccess(); }
                });
            });
        } else {
            grcmcs.minecraft.mods.pomkotsmechs.platform.client.ClientNetworking.registerReceiver(type, receiver);
        }
    }

    public static void sendToServer(Identifier id, FriendlyByteBuf buf) {
        grcmcs.minecraft.mods.pomkotsmechs.platform.client.ClientNetworking.send(new RawPayload(type(id), RawPayload.toBytes(buf)));
    }

    public static void sendToPlayer(ServerPlayer player, Identifier id, FriendlyByteBuf buf) {
        ServerPlayNetworking.send(player, new RawPayload(type(id), RawPayload.toBytes(buf)));
    }

    public static void sendToPlayers(Iterable<ServerPlayer> players, Identifier id, FriendlyByteBuf buf) {
        RawPayload payload = new RawPayload(type(id), RawPayload.toBytes(buf));
        for (ServerPlayer p : players) ServerPlayNetworking.send(p, payload);
    }
}
