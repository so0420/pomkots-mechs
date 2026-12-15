package grcmcs.minecraft.mods.pomkotsmechs.port;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

/**
 * 26.3 port: item stack NBT lives in minecraft:custom_data (see guide/common.md §9).
 * Reads return COPIES: rewrite "get tag, mutate" as {@link #edit} or "get, mutate, {@link #set}".
 */
public final class ItemNbt {
    private ItemNbt() {}

    /** Copy of the custom tag (empty if none). Replaces read-only getOrCreateTag()/getTag(). */
    public static CompoundTag get(ItemStack s) {
        return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    /** Copy of the custom tag or null (keeps old "getTag() == null" branches). */
    public static @Nullable CompoundTag getOrNull(ItemStack s) {
        CustomData d = s.get(DataComponents.CUSTOM_DATA);
        return d == null ? null : d.copyTag();
    }

    public static boolean has(ItemStack s) {
        return s.has(DataComponents.CUSTOM_DATA);
    }

    /** Replaces getOrCreateTag() followed by mutations. */
    public static void edit(ItemStack s, Consumer<CompoundTag> f) {
        CustomData.update(DataComponents.CUSTOM_DATA, s, f);
    }

    public static void set(ItemStack s, @Nullable CompoundTag t) {
        if (t == null) s.remove(DataComponents.CUSTOM_DATA);
        else CustomData.set(DataComponents.CUSTOM_DATA, s, t);
    }
}
