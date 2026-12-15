package grcmcs.minecraft.mods.pomkotsmechs.platform;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Replacement for Architectury's RegistrySupplier (26.3 port, Fabric only).
 * Holds a lazily registered value created by {@link DeferredRegister#register()}.
 */
public final class RegistrySupplier<T> implements Supplier<T> {
    private final ResourceKey<T> key;
    private T value;
    private Holder<T> holder;

    RegistrySupplier(ResourceKey<T> key) {
        this.key = key;
    }

    void bind(T value, Holder<T> holder) {
        this.value = value;
        this.holder = holder;
    }

    @Override
    public T get() {
        return Objects.requireNonNull(value, () -> "Registry entry not registered yet: " + key);
    }

    public boolean isPresent() {
        return value != null;
    }

    public Identifier getId() {
        return key.identifier();
    }

    public ResourceKey<T> getKey() {
        return key;
    }

    public Holder<T> holder() {
        return Objects.requireNonNull(holder, () -> "Registry entry not registered yet: " + key);
    }

    @SuppressWarnings("unchecked")
    public ResourceKey<? extends Registry<T>> registryKey() {
        return (ResourceKey<? extends Registry<T>>) (Object) key.registryKey();
    }
}
