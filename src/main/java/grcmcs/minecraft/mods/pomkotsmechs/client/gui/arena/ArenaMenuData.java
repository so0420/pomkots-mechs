package grcmcs.minecraft.mods.pomkotsmechs.client.gui.arena;

import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class ArenaMenuData {

    public static class Entry {
        private String arenaId;
        private List<ArenaRankingEntry> rankings;
        private int mode;
        private ItemStack mechDataPadStack;

        public Entry(String arenaId, int mode, ItemStack mechDataPadStack, List<ArenaRankingEntry> rankings) {
            this.arenaId = arenaId;
            this.mode = mode;
            this.mechDataPadStack = mechDataPadStack;
            this.rankings = rankings;
        }

        public String getArenaId() {
            return arenaId;
        }

        public ItemStack getMechDataPadStack() {
            return mechDataPadStack;
        }

        public int getMode() {
            return mode;
        }

        public List<ArenaRankingEntry> getRankings() {
            return rankings;
        }
    }

    public static void write(
            FriendlyByteBuf buf,
            Entry entry
    ){
        buf.writeUtf(entry.arenaId);
        buf.writeInt(entry.mode);
        ItemStack.OPTIONAL_STREAM_CODEC.encode(registryBuf(buf), Objects.requireNonNullElse(entry.mechDataPadStack, ItemStack.EMPTY));

        writeRankings(buf, entry.rankings);
    }

    // PORT-NOTE(26.3): FriendlyByteBuf.writeItem/readItem are gone; ItemStacks need a RegistryFriendlyByteBuf.
    // Menu opening data and S2C packets already carry one. A plain FriendlyByteBuf is wrapped (same bytes) with
    // empty registries, which can only encode ItemStack.EMPTY (the only stack ArenaManager.broadcastRankingUpdate sends).
    private static RegistryFriendlyByteBuf registryBuf(FriendlyByteBuf buf) {
        if (buf instanceof RegistryFriendlyByteBuf registryFriendlyByteBuf) {
            return registryFriendlyByteBuf;
        }

        return new RegistryFriendlyByteBuf(buf, RegistryAccess.EMPTY);
    }

    private static void writeRankings(
            FriendlyByteBuf buf,
            List<ArenaRankingEntry> rankings
    ) {
        buf.writeInt(rankings.size());

        for (ArenaRankingEntry entry : rankings) {
            buf.writeUUID(
                    entry.getFighterId()
            );

            buf.writeUtf(
                    entry.getDisplayName()
            );

            buf.writeInt(
                    entry.getRating()
            );

            buf.writeUtf(
                    entry.getComment()
            );

            buf.writeUtf(
                    entry.getMechName()
            );

            buf.writeInt(
                    entry.getWins()
            );

            buf.writeInt(
                    entry.getLosses()
            );

            buf.writeInt(
                    entry.getType()
            );

            buf.writeBoolean(
                    entry.isOnline()
            );
        }
    }

    public static Entry read(
            FriendlyByteBuf buf
    ) {
        String arenaId = buf.readUtf();
        int mode = buf.readInt();
        ItemStack mechDataPackStack = ItemStack.OPTIONAL_STREAM_CODEC.decode(registryBuf(buf));

        int size = buf.readInt();

        List<ArenaRankingEntry> result =
                new ArrayList<>();

        for (int i = 0; i < size; i++) {

            ArenaRankingEntry entry =
                    new ArenaRankingEntry();

            entry.setFighterId(
                    buf.readUUID()
            );

            entry.setDisplayName(
                    buf.readUtf()
            );

            entry.setRating(
                    buf.readInt()
            );

            entry.setComment(
                    buf.readUtf()
            );

            entry.setMechName(
                    buf.readUtf()
            );

            entry.setWins(
                    buf.readInt()
            );

            entry.setLosses(
                    buf.readInt()
            );

            entry.setType(
                    buf.readInt()
            );

            entry.setOnline(
                    buf.readBoolean()
            );

            result.add(entry);
        }

        return new Entry(arenaId, mode, mechDataPackStack, result);
    }
}
