package grcmcs.minecraft.mods.pomkotsmechs.platform;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Supplier;

/**
 * Replacement for Architectury's DeferredRegister (26.3 port, Fabric only).
 * Entries are created and registered, in declaration order, when {@link #register()} is called.
 * While an entry's supplier runs, {@link RegistrationContext} exposes its key so that
 * Item.Properties / BlockBehaviour.Properties created inside it get their id set automatically
 * (26.x requires the id before the Item/Block constructor runs).
 */
public final class DeferredRegister<T> implements Iterable<RegistrySupplier<T>> {
    private final String modId;
    private final ResourceKey<? extends Registry<T>> registryKey;
    private final List<Entry<T, ?>> entries = new ArrayList<>();
    private boolean registered;

    private DeferredRegister(String modId, ResourceKey<? extends Registry<T>> registryKey) {
        this.modId = modId;
        this.registryKey = registryKey;
    }

    public static <T> DeferredRegister<T> create(String modId, ResourceKey<? extends Registry<T>> registryKey) {
        return new DeferredRegister<>(modId, registryKey);
    }

    public <R extends T> RegistrySupplier<R> register(String name, Supplier<? extends R> supplier) {
        return register(Identifier.fromNamespaceAndPath(modId, name), supplier);
    }

    @SuppressWarnings("unchecked")
    public <R extends T> RegistrySupplier<R> register(Identifier id, Supplier<? extends R> supplier) {
        ResourceKey<R> key = (ResourceKey<R>) (Object) ResourceKey.create(registryKey, id);
        RegistrySupplier<R> rs = new RegistrySupplier<>(key);
        entries.add(new Entry<>(rs, supplier));
        if (registered) {
            registerEntry(entries.getLast());
        }
        return rs;
    }

    public void register() {
        if (registered) return;
        registered = true;
        for (Entry<T, ?> e : entries) {
            registerEntry(e);
        }
    }

    /** Iterates the declared entries (Architectury's DeferredRegister was Iterable too). */
    @SuppressWarnings("unchecked")
    @Override
    public Iterator<RegistrySupplier<T>> iterator() {
        return entries.stream().map(e -> (RegistrySupplier<T>) (Object) e.supplier()).iterator();
    }

    @SuppressWarnings("unchecked")
    private <R extends T> void registerEntry(Entry<T, R> e) {
        Registry<T> registry = (Registry<T>) BuiltInRegistries.REGISTRY.getValue(registryKey.identifier());
        if (registry == null) throw new IllegalStateException("Unknown registry " + registryKey);
        ResourceKey<T> key = (ResourceKey<T>) (Object) e.supplier.getKey();
        R value;
        RegistrationContext.push(key);
        try {
            value = e.factory.get();
        } finally {
            RegistrationContext.pop();
        }
        Holder<T> holder = Registry.registerForHolder(registry, key, value);
        e.supplier.bind(value, (Holder<R>) (Object) holder);
    }

    private record Entry<T, R extends T>(RegistrySupplier<R> supplier, Supplier<? extends R> factory) {}
}
