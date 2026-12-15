package grcmcs.minecraft.mods.pomkotsmechs.misc.arena.dto;

import net.minecraft.core.UUIDUtil;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import com.mojang.serialization.DynamicOps;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;

import java.util.UUID;

public class ArenaFighterData {
    public enum FighterType {
        PLAYER,
        NPC
    }

    private UUID fighterId = UUID.randomUUID();

    private FighterType type = FighterType.NPC;

    private String displayName = "";

    private int rating = 0;

    private int wins = 0;

    private int losses = 0;

    private int draws = 0;

    private long lastBattleTime = 0;

    private String comment = "";

    private String aiLevel = "";

    private Identifier texture = PomkotsMechs.id("textures/entity/pilot/mech_pilot_wide.png");

    private Identifier model = PomkotsMechs.id("mech_pilot_wide");

    private ArenaRank rank = ArenaRank.E;

    private ArenaMechData mechData;

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public int getDraws() {
        return draws;
    }

    public void setDraws(int draws) {
        this.draws = draws;
    }

    public UUID getFighterId() {
        return fighterId;
    }

    public void setFighterId(UUID fighterId) {
        this.fighterId = fighterId;
    }

    public long getLastBattleTime() {
        return lastBattleTime;
    }

    public void setLastBattleTime(long lastBattleTime) {
        this.lastBattleTime = lastBattleTime;
    }

    public int getLosses() {
        return losses;
    }

    public void setLosses(int losses) {
        this.losses = losses;
    }

    public ArenaMechData getMechData() {
        return mechData;
    }

    public void setMechData(ArenaMechData mechData) {
        this.mechData = mechData;
    }

    public ArenaRank getRank() {
        return rank;
    }

    public void setRank(ArenaRank rank) {
        this.rank = rank;
    }

    public int getRating() {
        return rating;
    }

    public void setRating(int rating) {
        this.rating = rating;
    }

    public FighterType getType() {
        return type;
    }

    public void setType(FighterType type) {
        this.type = type;
    }

    public int getWins() {
        return wins;
    }

    public void setWins(int wins) {
        this.wins = wins;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public String getAiLevel() {
        return aiLevel;
    }

    public void setAiLevel(String aiLevel) {
        this.aiLevel = aiLevel;
    }

    public Identifier getModel() {
        return model;
    }

    public void setModel(Identifier model) {
        this.model = model;
    }

    public Identifier getTexture() {
        return texture;
    }

    public void setTexture(Identifier texture) {
        this.texture = texture;
    }

    public CompoundTag save(DynamicOps<Tag> ops) {

        CompoundTag tag = new CompoundTag();

        tag.store("FighterId", UUIDUtil.CODEC, fighterId);

        tag.putString("Name", displayName);
        tag.putString("Comment", comment);

        tag.putInt("Rating", rating);

        if (type == FighterType.PLAYER) {
            tag.putInt("Type", 0);
        } else {
            tag.putInt("Type", 1);
        }

        tag.putInt("Wins", wins);
        tag.putInt("Losses", losses);
        tag.putInt("Draws", draws);

        tag.putString("AiLevel", aiLevel);
        tag.putString("Texture", texture.toString());
        tag.putString("Model", model.toString());

        tag.put("Mech", mechData.save(ops));

        return tag;
    }

    public static ArenaFighterData load(CompoundTag tag, DynamicOps<Tag> ops) {
        ArenaFighterData data = new ArenaFighterData();

        data.fighterId = tag.read("FighterId", UUIDUtil.CODEC).orElseThrow();

        data.displayName = tag.getStringOr("Name", "");
        data.comment = tag.getStringOr("Comment", "");

        data.rating = tag.getIntOr("Rating", 0);

        data.wins = tag.getIntOr("Wins", 0);
        data.losses = tag.getIntOr("Losses", 0);
        data.draws = tag.getIntOr("Draws", 0);

        var type = tag.getIntOr("Type", 0);
        if (type == 0) {
            data.type = FighterType.PLAYER;
        } else {
            data.type = FighterType.NPC;
        }

        data.aiLevel = tag.getStringOr("AiLevel", "");
        data.texture = Identifier.parse(tag.getStringOr("Texture", ""));
        data.model = Identifier.parse(tag.getStringOr("Model", ""));

        data.mechData =
                ArenaMechData.load(tag.getCompoundOrEmpty("Mech"), ops);

        return data;
    }
}
