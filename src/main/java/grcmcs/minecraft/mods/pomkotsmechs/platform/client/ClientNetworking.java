package grcmcs.minecraft.mods.pomkotsmechs.platform.client;

import grcmcs.minecraft.mods.pomkotsmechs.platform.Env;
import grcmcs.minecraft.mods.pomkotsmechs.platform.NetworkManager;
import grcmcs.minecraft.mods.pomkotsmechs.platform.RawPayload;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;

/** Client half of {@link NetworkManager}; only loaded on the client. */
public final class ClientNetworking {
    private ClientNetworking() {}

    public static void registerReceiver(CustomPacketPayload.Type<RawPayload> type, NetworkManager.NetworkReceiver receiver) {
        ClientPlayNetworking.registerGlobalReceiver(type, (payload, ctx) -> {
            RegistryAccess access = ctx.player().registryAccess();
            RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(payload.data()), access);
            receiver.receive(buf, new NetworkManager.PacketContext() {
                @Override public Player getPlayer() { return ctx.player(); }
                @Override public void queue(Runnable runnable) { ctx.client().execute(runnable); }
                @Override public Env getEnvironment() { return Env.CLIENT; }
                @Override public RegistryAccess registryAccess() { return access; }
            });
        });
    }

    public static void send(RawPayload payload) {
        ClientPlayNetworking.send(payload);
    }
}
