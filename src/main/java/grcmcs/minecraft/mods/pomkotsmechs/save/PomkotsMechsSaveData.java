package grcmcs.minecraft.mods.pomkotsmechs.save;

import net.minecraft.core.UUIDUtil;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class PomkotsMechsSaveData extends SavedData {
    private static final String DATA_NAME = PomkotsMechs.nbtName("SaveData");
    private final Map<UUID, MechLocation> mechPositions = new HashMap<>();

    public record MechLocation(ResourceKey<Level> dimension, ChunkPos chunkPos) {}

    // PORT-NOTE(26.3): SavedData is keyed by an Identifier now; the old name "pomkotsmechsSaveData" is not a
    // valid Identifier path, so it is lowercased (file data/pomkotsmechs/pomkotsmechssavedata.dat).
    public static final SavedDataType<PomkotsMechsSaveData> TYPE = new SavedDataType<>(
            PomkotsMechs.id(DATA_NAME.toLowerCase(Locale.ROOT)),
            PomkotsMechsSaveData::new,
            CompoundTag.CODEC.xmap(PomkotsMechsSaveData::load, data -> data.save(new CompoundTag())),
            null);

    public static PomkotsMechsSaveData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage()
                .computeIfAbsent(TYPE);
    }

    public static PomkotsMechsSaveData load(CompoundTag tag) {
        PomkotsMechsSaveData data = new PomkotsMechsSaveData();
        ListTag list = tag.getListOrEmpty("mechs");
        for (Tag t : list) {
            CompoundTag entry = (CompoundTag) t;
            UUID uuid = entry.read("uuid", UUIDUtil.CODEC).orElseThrow();
            Identifier dimId = Identifier.parse(entry.getStringOr("dimension", ""));
            ResourceKey<Level> dim = ResourceKey.create(Registries.DIMENSION, dimId);
            int x = entry.getIntOr("x", 0);
            int z = entry.getIntOr("z", 0);
            data.mechPositions.put(uuid, new MechLocation(dim, new ChunkPos(x, z)));
        }
        return data;
    }

    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Map.Entry<UUID, MechLocation> e : mechPositions.entrySet()) {
            CompoundTag entry = new CompoundTag();
            entry.store("uuid", UUIDUtil.CODEC, e.getKey());
            entry.putString("dimension", e.getValue().dimension.identifier().toString());
            entry.putInt("x", e.getValue().chunkPos.x());
            entry.putInt("z", e.getValue().chunkPos.z());
            list.add(entry);
        }
        tag.put("mechs", list);
        return tag;
    }

    public void updateMech(UUID uuid, ResourceKey<Level> dim, ChunkPos pos) {
        mechPositions.put(uuid, new MechLocation(dim, pos));
        setDirty();
    }

    public void removeMech(UUID uuid) {
        mechPositions.remove(uuid);
        setDirty();
    }

    public MechLocation get(UUID uuid) {
        return mechPositions.get(uuid);
    }
}
