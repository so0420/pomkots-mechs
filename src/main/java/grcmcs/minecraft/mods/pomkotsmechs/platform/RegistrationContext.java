package grcmcs.minecraft.mods.pomkotsmechs.platform;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;

/** Key of the registry entry whose factory is currently running (see DeferredRegister). */
public final class RegistrationContext {
    private static final ThreadLocal<Deque<ResourceKey<?>>> STACK = ThreadLocal.withInitial(ArrayDeque::new);

    private RegistrationContext() {}

    static void push(ResourceKey<?> key) { STACK.get().push(key); }

    static void pop() { STACK.get().pop(); }

    @SuppressWarnings("unchecked")
    public static @Nullable ResourceKey<Item> currentItem() {
        ResourceKey<?> k = STACK.get().peek();
        return k != null && k.isFor(Registries.ITEM) ? (ResourceKey<Item>) k : null;
    }

    @SuppressWarnings("unchecked")
    public static @Nullable ResourceKey<Block> currentBlock() {
        ResourceKey<?> k = STACK.get().peek();
        return k != null && k.isFor(Registries.BLOCK) ? (ResourceKey<Block>) k : null;
    }
}
