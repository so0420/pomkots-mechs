package grcmcs.minecraft.mods.pomkotsmechs.mission.runtime;

import grcmcs.minecraft.mods.pomkotsmechs.mission.runtime.MissionInstance;
import grcmcs.minecraft.mods.pomkotsmechs.mission.runtime.PendingMissionCallback;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

public final class MissionSavedData extends SavedData {
    public static final String DATA_NAME = "pomkotsmechs_missions";
    private final Map<UUID, MissionInstance> instances = new LinkedHashMap<>();
    private final Map<UUID, PendingMissionCallback> pendingCallbacks = new LinkedHashMap<>();

    // PORT-NOTE(26.3): SavedData is keyed by an Identifier now (file data/pomkotsmechs/pomkotsmechs_missions.dat).
    public static final SavedDataType<MissionSavedData> TYPE = new SavedDataType<>(
            PomkotsMechs.id(DATA_NAME),
            MissionSavedData::new,
            CompoundTag.CODEC.xmap(MissionSavedData::load, data -> data.save(new CompoundTag())),
            null);

    public static MissionSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public Map<UUID, MissionInstance> instances() { return instances; }
    public Map<UUID, PendingMissionCallback> pendingCallbacks() { return pendingCallbacks; }

    public void addInstance(MissionInstance instance) {
        instances.put(instance.instanceId(), instance);
        setDirty();
    }

    public MissionInstance removeInstance(UUID id) {
        MissionInstance removed = instances.remove(id);
        if (removed != null) setDirty();
        return removed;
    }

    public void addPendingCallback(PendingMissionCallback callback) {
        pendingCallbacks.put(callback.callbackId(), callback);
        setDirty();
    }

    public void removePendingCallback(UUID id) {
        if (pendingCallbacks.remove(id) != null) setDirty();
    }

    public @NotNull CompoundTag save(CompoundTag tag) {
        ListTag instanceTags = new ListTag();
        instances.values().forEach(instance -> instanceTags.add(instance.save()));
        tag.put("Instances", instanceTags);

        ListTag callbackTags = new ListTag();
        pendingCallbacks.values().forEach(callback -> callbackTags.add(callback.save()));
        tag.put("PendingCallbacks", callbackTags);
        return tag;
    }

    public static MissionSavedData load(CompoundTag tag) {
        MissionSavedData data = new MissionSavedData();
        for (Tag element : tag.getListOrEmpty("Instances")) {
            MissionInstance instance = MissionInstance.load((CompoundTag) element);
            data.instances.put(instance.instanceId(), instance);
        }
        for (Tag element : tag.getListOrEmpty("PendingCallbacks")) {
            PendingMissionCallback callback = PendingMissionCallback.load((CompoundTag) element);
            data.pendingCallbacks.put(callback.callbackId(), callback);
        }
        return data;
    }
}
