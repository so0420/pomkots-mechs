package grcmcs.minecraft.mods.pomkotsmechs.platform;

import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider;
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

/**
 * Replacement for Architectury's MenuRegistry extended menus (26.3 port, Fabric only).
 * The opening data is still written to / read from a FriendlyByteBuf, carried as a length-prefixed byte array.
 */
public final class MenuRegistry {
    private MenuRegistry() {}

    @FunctionalInterface
    public interface ExtendedMenuTypeFactory<T extends AbstractContainerMenu> {
        T create(int containerId, Inventory inventory, FriendlyByteBuf buf);
    }

    private static final StreamCodec<RegistryFriendlyByteBuf, FriendlyByteBuf> BUF_CODEC = StreamCodec.of(
            (out, data) -> out.writeByteArray(RawPayload.toBytes(data)),
            in -> new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(in.readByteArray()), in.registryAccess()));

    public static <T extends AbstractContainerMenu> MenuType<T> ofExtended(ExtendedMenuTypeFactory<T> factory) {
        return new ExtendedMenuType<>(factory::create, BUF_CODEC);
    }

    public static void openExtendedMenu(ServerPlayer player, MenuProvider provider, Consumer<FriendlyByteBuf> bufWriter) {
        player.openMenu(new ExtendedMenuProvider<FriendlyByteBuf>() {
            @Override
            public FriendlyByteBuf getScreenOpeningData(ServerPlayer sp) {
                RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), sp.registryAccess());
                bufWriter.accept(buf);
                return buf;
            }

            @Override
            public Component getDisplayName() {
                return provider.getDisplayName();
            }

            @Override
            public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player p) {
                return provider.createMenu(containerId, inventory, p);
            }
        });
    }
}
