package grcmcs.minecraft.mods.pomkotsmechs.port;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.Optional;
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

    /**
     * FIX(26.3): 1.20.1 NbtUtils.readBlockPos/writeBlockPos used a {X:..,Y:..,Z:..} compound (the form map makers
     * type in /setblock and /data). 26.3 BlockPos.CODEC only reads an [I;x,y,z] int array. Accept both forms.
     */
    public static Optional<BlockPos> readBlockPos(CompoundTag tag, String key) {
        if (tag.get(key) instanceof CompoundTag c) {
            return Optional.of(new BlockPos(c.getIntOr("X", 0), c.getIntOr("Y", 0), c.getIntOr("Z", 0)));
        }
        return tag.contains(key) ? tag.read(key, BlockPos.CODEC) : Optional.empty();
    }

    /** FIX(26.3): writes the 1.20.1 NbtUtils.writeBlockPos {X,Y,Z} compound form (read back by readBlockPos). */
    public static CompoundTag writeBlockPos(BlockPos pos) {
        CompoundTag c = new CompoundTag();
        c.putInt("X", pos.getX());
        c.putInt("Y", pos.getY());
        c.putInt("Z", pos.getZ());
        return c;
    }

    /** Read the whole ValueInput root back as a CompoundTag. */
    public static CompoundTag toTag(ValueInput in) {
        CompoundTag t = new CompoundTag();
        for (String k : in.keySet()) in.read(k, ExtraCodecs.NBT).ifPresent(v -> t.put(k, v));
        return t;
    }
}
