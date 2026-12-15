package grcmcs.minecraft.mods.pomkotsmechs.mixin;

import grcmcs.minecraft.mods.pomkotsmechs.platform.RegistrationContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 26.3 port: BlockBehaviour.Properties created inside a DeferredRegister block factory get the entry's id. */
@Mixin(BlockBehaviour.Properties.class)
public abstract class BlockPropertiesIdMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void pomkots$setPendingId(CallbackInfo ci) {
        ResourceKey<Block> key = RegistrationContext.currentBlock();
        if (key != null) ((BlockBehaviour.Properties) (Object) this).setId(key);
    }
}
