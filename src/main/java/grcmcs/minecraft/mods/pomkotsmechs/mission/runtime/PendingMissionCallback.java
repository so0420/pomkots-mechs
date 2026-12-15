package grcmcs.minecraft.mods.pomkotsmechs.mission.runtime;

import net.minecraft.core.UUIDUtil;
import grcmcs.minecraft.mods.pomkotsmechs.mission.runtime.MissionResult;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public record PendingMissionCallback(
        UUID callbackId,
        UUID ownerId,
        String ownerName,
        Identifier missionId,
        UUID instanceId,
        MissionResult result,
        List<String> commands
) {
    public PendingMissionCallback {
        commands = List.copyOf(commands);
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.store("CallbackId", UUIDUtil.CODEC, callbackId);
        tag.store("OwnerId", UUIDUtil.CODEC, ownerId);
        tag.putString("OwnerName", ownerName);
        tag.putString("MissionId", missionId.toString());
        if (instanceId != null) tag.store("InstanceId", UUIDUtil.CODEC, instanceId);
        tag.putString("Result", result.name());
        ListTag commandTags = new ListTag();
        commands.forEach(command -> commandTags.add(StringTag.valueOf(command)));
        tag.put("Commands", commandTags);
        return tag;
    }

    public static PendingMissionCallback load(CompoundTag tag) {
        List<String> commands = new ArrayList<>();
        for (Tag element : tag.getListOrEmpty("Commands")) commands.add(element.asString().orElse(""));
        return new PendingMissionCallback(
                tag.read("CallbackId", UUIDUtil.CODEC).orElseThrow(),
                tag.read("OwnerId", UUIDUtil.CODEC).orElseThrow(),
                tag.getStringOr("OwnerName", ""),
                Identifier.parse(tag.getStringOr("MissionId", "")),
                tag.read("InstanceId", UUIDUtil.CODEC).isPresent() ? tag.read("InstanceId", UUIDUtil.CODEC).orElseThrow() : null,
                MissionResult.valueOf(tag.getStringOr("Result", "")),
                commands
        );
    }
}
