package grcmcs.minecraft.mods.pomkotsmechs.misc.arena.dto;

import com.mojang.serialization.DynamicOps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;

import java.util.*;

public class ArenaInstance {

    private String arenaId;

    private String displayName;

    private ArenaMatchData activeMatch;

    private final Map<UUID, ArenaFighterData>
            fighters = new HashMap<>();

    private final List<ArenaBattleRecord>
            battleHistory = new ArrayList<>();

    private GlobalPos controllerPos;

    ArenaInstance() {

    }

    // PORT-NOTE(26.3): ops (registry-aware NbtOps) are threaded down so the mech part ItemStacks can be encoded.
    public CompoundTag save(DynamicOps<Tag> ops) {
        CompoundTag tag =
                new CompoundTag();

        tag.putString(
                "ArenaId",
                arenaId
        );

        tag.putString(
                "DisplayName",
                displayName
        );

        // POS
        if (controllerPos != null) {
            CompoundTag posTag =
                    new CompoundTag();

            posTag.putString(
                    "Dimension",
                    controllerPos.dimension()
                            .identifier()
                            .toString()
            );

            posTag.putInt(
                    "X",
                    controllerPos.pos().getX()
            );

            posTag.putInt(
                    "Y",
                    controllerPos.pos().getY()
            );

            posTag.putInt(
                    "Z",
                    controllerPos.pos().getZ()
            );

            tag.put(
                    "ControllerPos",
                    posTag
            );
        }

        // Fighter
        ListTag fighterList = new ListTag();

        for (ArenaFighterData fighter : fighters.values()) {
            fighterList.add(fighter.save(ops));
        }

        tag.put("Fighters", fighterList);

        // History
        ListTag historyList = new ListTag();

        for (ArenaBattleRecord record : battleHistory) {
            historyList.add(record.save());
        }

        tag.put("History", historyList);

        // Match
        if (activeMatch != null) {
            tag.put(
                    "ActiveMatch",
                    activeMatch.save()
            );
        }

        return tag;
    }

    public static ArenaInstance load(CompoundTag tag, DynamicOps<Tag> ops) {
        ArenaInstance arena =
                new ArenaInstance();

        arena.arenaId = tag.getStringOr("ArenaId", "");
        arena.displayName = tag.getStringOr("DisplayName", "");

        // POS
        if (tag.contains("ControllerPos")) {
            CompoundTag posTag =
                    tag.getCompoundOrEmpty(
                            "ControllerPos"
                    );

            ResourceKey<Level> dimension =
                    ResourceKey.create(
                            Registries.DIMENSION,
                            Identifier.parse(
                                    posTag.getStringOr(
                                            "Dimension"
                                    , "")
                            )
                    );

            BlockPos pos =
                    new BlockPos(
                            posTag.getIntOr("X", 0),
                            posTag.getIntOr("Y", 0),
                            posTag.getIntOr("Z", 0)
                    );

            arena.controllerPos =
                    GlobalPos.of(
                            dimension,
                            pos
                    );
        }

        // Fighter
        ListTag fighterList =
                tag.getListOrEmpty("Fighters");

        for (Tag element : fighterList) {
            ArenaFighterData fighter =
                    ArenaFighterData.load(
                            (CompoundTag) element,
                            ops
                    );

            arena.fighters.put(
                    fighter.getFighterId(),
                    fighter
            );
        }

        // History
        ListTag historyList =
                tag.getListOrEmpty("History");

        for (Tag element : historyList) {
            arena.battleHistory.add(
                    ArenaBattleRecord.load(
                            (CompoundTag) element
                    )
            );
        }

        // Match
        if (tag.contains(
                "ActiveMatch"
        )) {

            arena.activeMatch =
                    ArenaMatchData.load(
                            tag.getCompoundOrEmpty(
                                    "ActiveMatch"
                            )
                    );
        }

        return arena;
    }

    // getter/setter
    public ArenaMatchData getActiveMatch() {
        return activeMatch;
    }

    public void setActiveMatch(ArenaMatchData activeMatch) {
        this.activeMatch = activeMatch;
    }

    public String getArenaId() {
        return arenaId;
    }

    public void setArenaId(String arenaId) {
        this.arenaId = arenaId;
    }

    public List<ArenaBattleRecord> getBattleHistory() {
        return battleHistory;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public Map<UUID, ArenaFighterData> getFighters() {
        return fighters;
    }

    public void addFighter(ArenaFighterData fighter) {
        this.fighters.put(fighter.getFighterId(), fighter);
    }

    public ArenaFighterData getFighter(UUID fighter) {
        return this.fighters.get(fighter);
    }

    public void removeFighter(UUID fighter) {
        this.fighters.remove(fighter);
    }

    public GlobalPos getControllerPos() {
        return controllerPos;
    }

    public void setControllerPos(GlobalPos controllerPos) {
        this.controllerPos = controllerPos;
    }
}
