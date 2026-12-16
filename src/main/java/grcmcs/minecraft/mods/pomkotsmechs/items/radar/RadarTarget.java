package grcmcs.minecraft.mods.pomkotsmechs.items.radar;

import grcmcs.minecraft.mods.pomkotsmechs.port.NbtBridge;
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
            case "coord"  -> new CoordTarget(NbtBridge.readBlockPos(tag, "pos").orElse(BlockPos.ZERO), // FIX(26.3): accept 1.20.1 {X,Y,Z}
                    label, Identifier.parse(level));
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
            // FIX(26.3): keep the 1.20.1 NbtUtils.writeBlockPos {X,Y,Z} compound form.
            tag.put("pos", NbtBridge.writeBlockPos(c.pos()));
        }

        return tag;
    }

    String label();
    Identifier dimension();
}