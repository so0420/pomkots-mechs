package grcmcs.minecraft.mods.pomkotsmechs.misc.arena.dto;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.config.datapack.PomkotsDataPackManager;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.BasePartsItem;
import grcmcs.minecraft.mods.pomkotsmechs.misc.arena.core.ArenaManager;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jetbrains.annotations.NotNull;

import java.nio.charset.StandardCharsets;
import java.util.*;

public class ArenaSavedData extends SavedData {
    public static final String DATA_NAME = "pomkotsmechs_mech_arena";

    private final Map<String, ArenaInstance>
            arenas = new HashMap<>();

    // PORT-NOTE(26.3): SavedData is keyed by an Identifier now (file data/pomkotsmechs/pomkotsmechs_mech_arena.dat).
    // The codec keeps the CompoundTag layout but passes the registry-aware ops down, because the arena
    // fighters store their mech parts as ItemStacks (which need registries to encode/decode).
    private static final Codec<ArenaSavedData> CODEC = new Codec<>() {
        @Override
        public <T> DataResult<Pair<ArenaSavedData, T>> decode(DynamicOps<T> ops, T input) {
            Tag tag = ops.convertTo(NbtOps.INSTANCE, input);
            if (!(tag instanceof CompoundTag compound)) {
                return DataResult.error(() -> "Not a compound tag: " + tag);
            }
            return DataResult.success(Pair.of(load(compound, tagOps(ops)), ops.empty()));
        }

        @Override
        public <T> DataResult<T> encode(ArenaSavedData input, DynamicOps<T> ops, T prefix) {
            return DataResult.success(NbtOps.INSTANCE.convertTo(ops, input.save(new CompoundTag(), tagOps(ops))));
        }
    };

    public static final SavedDataType<ArenaSavedData> TYPE = new SavedDataType<>(
            PomkotsMechs.id(DATA_NAME),
            ArenaSavedData::create,
            CODEC,
            null);

    private static DynamicOps<Tag> tagOps(DynamicOps<?> ops) {
        return ops instanceof RegistryOps<?> registryOps ? registryOps.withParent(NbtOps.INSTANCE) : NbtOps.INSTANCE;
    }

    public static ArenaSavedData get(MinecraftServer server) {
        ServerLevel level = server.overworld();

        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    private static ArenaSavedData create() {
        var data = new ArenaSavedData();

        data.setDirty();

        return data;
    }

    public Map<String, ArenaInstance> getArenas() {
        return arenas;
    }

    public ArenaInstance getArena(
            String arenaId
    ) {
        return arenas.get(arenaId);
    }

    public ArenaInstance getOrCreateArena(
            String arenaId
    ) {
        return arenas.computeIfAbsent(
                arenaId,
                id -> {
                    ArenaInstance arena = createArena(arenaId, null);
                    setDirty();

                    return arena;
                }
        );
    }

    private static ArenaInstance createArena(String arenaId, GlobalPos controllerPos) {
        ArenaInstance arena = new ArenaInstance();

        arena.setArenaId(arenaId);
        arena.setDisplayName(arenaId);

        for (var npc: PomkotsDataPackManager.getInstance().getDataPack().getFighterPoolItems()) {
            ArenaFighterData fighter = new ArenaFighterData();
            UUID fighterId = UUID.nameUUIDFromBytes(
                    ("arena:" + npc.name).getBytes(StandardCharsets.UTF_8)
            );

            fighter.setFighterId(fighterId);
            fighter.setAiLevel(npc.ai_level);
            fighter.setDisplayName(npc.name);
            fighter.setComment(npc.comment);
            fighter.setRating(npc.initial_rate);
            fighter.setWins(npc.win);
            fighter.setLosses(npc.lose);
            fighter.setTexture(Identifier.parse(npc.texture));
            fighter.setModel(Identifier.parse(npc.model));
            fighter.setType(ArenaFighterData.FighterType.NPC);

            ArenaMechData mech = new ArenaMechData();
            mech.setMechName(npc.mech.name);
            mech.setTextureColor(npc.mech.texture_color);

            for (var part: npc.mech.parts) {
                var item = BuiltInRegistries.ITEM.getValue(Identifier.parse(part.item));

                if (item instanceof BasePartsItem bitem) {
                    var stack = new ItemStack(item);

                    if (part.level != 0) {
                        if (part.level <= bitem.getMaxLevel()) {
                            bitem.setLevel(stack, part.level);
                        } else {
                            bitem.setLevel(stack, bitem.getMaxLevel());
                        }
                    } else {
                        bitem.setLevel(stack, 1);
                    }

                    mech.getParts().set(part.slot, stack);
                }
            }

            fighter.setMechData(mech);

            arena.getFighters()
                    .put(
                            fighterId,
                            fighter
                    );

        }

        return arena;
    }

    public @NotNull CompoundTag save(CompoundTag tag, DynamicOps<Tag> ops) {
        ListTag arenaList =
                new ListTag();

        for (ArenaInstance arena : arenas.values()) {
            arenaList.add(
                arena.save(ops)
            );
        }

        tag.put(
                "Arenas",
                arenaList
        );

        return tag;
    }

    public static ArenaSavedData load(CompoundTag tag, DynamicOps<Tag> ops) {
        ArenaSavedData data = new ArenaSavedData();

        ListTag arenaList =
                tag.getListOrEmpty("Arenas");

        for (Tag element :
                arenaList) {

            ArenaInstance arena =
                    ArenaInstance.load(
                            (CompoundTag) element,
                            ops
                    );

            data.arenas.put(
                    arena.getArenaId(),
                    arena
            );
        }

        return data;
    }
}