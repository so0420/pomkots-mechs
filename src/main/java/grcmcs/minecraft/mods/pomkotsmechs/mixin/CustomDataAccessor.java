package grcmcs.minecraft.mods.pomkotsmechs.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.component.CustomData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The tag behind the component, without the deep copy of {@link CustomData#copyTag()}. Use it through ItemNbt.view. */
@Mixin(CustomData.class)
public interface CustomDataAccessor {
    @Accessor("tag")
    CompoundTag pomkotsmechs$getTag();
}
