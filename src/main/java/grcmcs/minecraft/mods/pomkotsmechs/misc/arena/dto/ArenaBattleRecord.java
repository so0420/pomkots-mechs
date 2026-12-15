package grcmcs.minecraft.mods.pomkotsmechs.misc.arena.dto;

import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;

import java.util.UUID;

public class ArenaBattleRecord {
    private UUID battleId;

    private UUID fighterA;

    private UUID fighterB;

    private UUID winner;

    private long battleTime;

    public UUID getBattleId() {
        return battleId;
    }

    public void setBattleId(UUID battleId) {
        this.battleId = battleId;
    }

    public CompoundTag save() {

        CompoundTag tag = new CompoundTag();

        tag.store("BattleId", UUIDUtil.CODEC, battleId);
        tag.store("FighterA", UUIDUtil.CODEC, fighterA);
        tag.store("FighterB", UUIDUtil.CODEC, fighterB);
        tag.store("Winner", UUIDUtil.CODEC, winner);
        tag.putLong("BattleTime", battleTime);

        return tag;
    }

    public static ArenaBattleRecord load(CompoundTag tag) {
        ArenaBattleRecord data = new ArenaBattleRecord();

        data.battleId = tag.read("BattleId", UUIDUtil.CODEC).orElseThrow();
        data.fighterA = tag.read("FighterA", UUIDUtil.CODEC).orElseThrow();
        data.fighterB = tag.read("FighterB", UUIDUtil.CODEC).orElseThrow();
        data.winner = tag.read("Winner", UUIDUtil.CODEC).orElseThrow();
        data.battleTime = tag.getLongOr("BattleTime", 0L);

        return data;
    }
}