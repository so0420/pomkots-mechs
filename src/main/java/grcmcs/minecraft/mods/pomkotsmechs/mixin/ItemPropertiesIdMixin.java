package grcmcs.minecraft.mods.pomkotsmechs.mixin;

import grcmcs.minecraft.mods.pomkotsmechs.platform.RegistrationContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 26.3 port: Item.Properties created inside a DeferredRegister item factory get the entry's id. */
@Mixin(Item.Properties.class)
public abstract class ItemPropertiesIdMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void pomkots$setPendingId(CallbackInfo ci) {
        ResourceKey<Item> key = RegistrationContext.currentItem();
        if (key != null) ((Item.Properties) (Object) this).setId(key);
    }
}
