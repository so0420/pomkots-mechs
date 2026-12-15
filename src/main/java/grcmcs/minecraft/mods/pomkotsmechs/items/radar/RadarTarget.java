package grcmcs.minecraft.mods.pomkotsmechs.items.radar;

import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;

import java.util.UUID;

public sealed interface RadarTarget permits RadarTarget.EntityTarget, RadarTarget.CoordTarget {

    record EntityTarget(
            UUID uuid,           // 解決済みUUID（未解決ならnull）
            String selector,     // セレクタ文字列
            String label,
            Identifier dimension // ④ディメンション
    ) implements RadarTarget {}

    record CoordTarget(
            BlockPos pos,
            String label,
            Identifier dimension // ④ディメンション
    ) implements RadarTarget {}

    // --- NBT serialize/deserialize ---

    static RadarTarget fromNbt(CompoundTag tag) {
        String type = tag.getStringOr("type", "");
        String selector = tag.getStringOr("selector", "");
        String label = tag.getStringOr("label", "");
        String level = tag.getStringOr("level", "");

        return switch (type) {
            case "entity" -> new EntityTarget(tag.read("uuid", UUIDUtil.CODEC).orElseThrow(), selector, label, Identifier.parse(level));
            case "coord"  -> new CoordTarget(tag.read("pos", BlockPos.CODEC).orElse(BlockPos.ZERO), label, Identifier.parse(level));
            default -> throw new IllegalArgumentException("Unknown target type: " + type);
        };
    }

    static CompoundTag toNbt(RadarTarget target) {
        CompoundTag tag = new CompoundTag();
        tag.putString("label", target.label());
        tag.putString("level", target.dimension().toString());

        if (target instanceof EntityTarget e){
            tag.putString("type", "entity");
            tag.store("uuid", UUIDUtil.CODEC, e.uuid());
            tag.putString("selector", e.selector);
        } else if (target instanceof CoordTarget c){
            tag.putString("type", "coord");
            // PORT-NOTE(26.3): NbtUtils.writeBlockPos is gone; BlockPos.CODEC stores an int array instead of the old {X,Y,Z} compound.
            tag.store("pos", BlockPos.CODEC, c.pos());
        }

        return tag;
    }

    String label();
    Identifier dimension();
}