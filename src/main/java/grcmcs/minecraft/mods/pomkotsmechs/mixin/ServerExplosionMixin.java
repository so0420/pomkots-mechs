package grcmcs.minecraft.mods.pomkotsmechs.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import grcmcs.minecraft.mods.pomkotsmechs.misc.ExplosionExposure;
import grcmcs.minecraft.mods.pomkotsmechs.misc.ExplosionNoDrop;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

/** Removes redundant work from this mod's own explosions, with identical results. Vanilla explosions are untouched. */
@Mixin(ServerExplosion.class)
public abstract class ServerExplosionMixin {

    @Inject(method = "calculateExplodedPositions", at = @At("HEAD"), cancellable = true)
    private void pomkotsmechs$skipUnusedBlockRays(CallbackInfoReturnable<List<BlockPos>> cir) {
        if ((Object) this instanceof ExplosionNoDrop explosion && explosion.skipUnusedBlockRays()) {
            cir.setReturnValue(new ArrayList<>());
        }
    }

    @WrapOperation(method = "hurtEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/ServerExplosion;getSeenPercent(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/entity/Entity;)F"))
    private float pomkotsmechs$fastSeenPercent(Vec3 center, Entity entity, Operation<Float> original) {
        if ((Object) this instanceof ExplosionNoDrop) {
            float exposure = ExplosionExposure.compute(center, entity);
            if (!Float.isNaN(exposure)) {
                return exposure;
            }
        }
        return original.call(center, entity);
    }
}
