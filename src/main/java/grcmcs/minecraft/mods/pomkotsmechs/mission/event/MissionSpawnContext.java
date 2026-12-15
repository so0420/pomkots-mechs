package grcmcs.minecraft.mods.pomkotsmechs.mission.event;

import net.minecraft.core.UUIDUtil;
import grcmcs.minecraft.mods.pomkotsmechs.mission.support.MissionEntityCleanupPolicy;

import net.minecraft.nbt.CompoundTag;

import java.util.UUID;

public record MissionSpawnContext(
        UUID instanceId,
        String sourceGroup,
        String objectiveGroup,
        MissionEntityCleanupPolicy objectiveCleanupPolicy,
        float healthModifier,
        float attackModifier,
        boolean raidBehavior,
        UUID defenseTargetId
) {
    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.store("InstanceId", UUIDUtil.CODEC, instanceId);
        tag.putString("SourceGroup", sourceGroup);
        tag.putString("ObjectiveGroup", objectiveGroup);
        tag.putString("ObjectiveCleanupPolicy", objectiveCleanupPolicy.name());
        tag.putFloat("HealthModifier", healthModifier);
        tag.putFloat("AttackModifier", attackModifier);
        tag.putBoolean("RaidBehavior", raidBehavior);
        if (defenseTargetId != null) tag.store("DefenseTargetId", UUIDUtil.CODEC, defenseTargetId);
        return tag;
    }

    public static MissionSpawnContext load(CompoundTag tag) {
        return new MissionSpawnContext(
                tag.read("InstanceId", UUIDUtil.CODEC).orElseThrow(),
                tag.getStringOr("SourceGroup", ""),
                tag.getStringOr("ObjectiveGroup", ""),
                MissionEntityCleanupPolicy.fromSerializedName(tag.getStringOr("ObjectiveCleanupPolicy", "")),
                tag.contains("HealthModifier") ? tag.getFloatOr("HealthModifier", 0.0F) : 1.0F,
                tag.contains("AttackModifier") ? tag.getFloatOr("AttackModifier", 0.0F) : 1.0F,
                tag.getBooleanOr("RaidBehavior", false),
                tag.read("DefenseTargetId", UUIDUtil.CODEC).isPresent() ? tag.read("DefenseTargetId", UUIDUtil.CODEC).orElseThrow() : null
        );
    }
}
