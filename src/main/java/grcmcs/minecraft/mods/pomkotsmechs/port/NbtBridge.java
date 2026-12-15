package grcmcs.minecraft.mods.pomkotsmechs.port;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.function.Consumer;

/** 26.3 port: bridges between legacy CompoundTag code and ValueInput/ValueOutput (see guide/common.md §4.3). */
public final class NbtBridge {
    private NbtBridge() {}

    /** Entity/BE data -> CompoundTag. */
    public static CompoundTag write(HolderLookup.Provider regs, Consumer<ValueOutput> writer) {
        TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, regs);
        writer.accept(out);
        return out.buildResult();
    }

    /** CompoundTag -> ValueInput. */
    public static ValueInput read(HolderLookup.Provider regs, CompoundTag tag) {
        return TagValueInput.create(ProblemReporter.DISCARDING, regs, tag);
    }

    /** Copy every key of a legacy CompoundTag into the ValueOutput root (keeps the old NBT layout). */
    public static void putAll(ValueOutput out, CompoundTag tag) {
        for (String k : tag.keySet()) out.store(k, ExtraCodecs.NBT, tag.get(k));
    }

    /** Read the whole ValueInput root back as a CompoundTag. */
    public static CompoundTag toTag(ValueInput in) {
        CompoundTag t = new CompoundTag();
        for (String k : in.keySet()) in.read(k, ExtraCodecs.NBT).ifPresent(v -> t.put(k, v));
        return t;
    }
}
