package grcmcs.minecraft.mods.pomkotsmechs.mixin;

import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(KeyMapping.class)
public interface KeyMappingAccessor {
    @Accessor("clickCount")
    int pomkotsmechs$getClickCount();

    @Accessor("clickCount")
    void pomkotsmechs$setClickCount(int clickCount);
}
