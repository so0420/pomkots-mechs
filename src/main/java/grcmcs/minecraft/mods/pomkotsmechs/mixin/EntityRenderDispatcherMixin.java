package grcmcs.minecraft.mods.pomkotsmechs.mixin;

import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.PomkotsThrowableProjectile;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderDispatcher.class)
public class EntityRenderDispatcherMixin {
    // PORT-NOTE(26.3): EntityRenderDispatcher.render is gone (extract/submit split); skipping the entity is done in
    // shouldRender, which is checked right before extraction. Camera position comes from its arguments.
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private <E extends Entity> void pomkotsmechs$hideUnderwaterProjectileFromAbove(
            E entity,
            Frustum culler,
            double camX,
            double camY,
            double camZ,
            float partialTick,
            CallbackInfoReturnable<Boolean> cir) {
        if (!(entity instanceof PomkotsThrowableProjectile) || entity.level() == null) {
            return;
        }

        BlockPos cameraPos = BlockPos.containing(camX, camY, camZ);
        if (entity.level().getFluidState(cameraPos).is(FluidTags.WATER)) {
            return;
        }

        double projectileX = Mth.lerp(partialTick, entity.xOld, entity.getX());
        double projectileY = Mth.lerp(partialTick, entity.yOld, entity.getY());
        double projectileZ = Mth.lerp(partialTick, entity.zOld, entity.getZ());
        BlockPos projectilePos = BlockPos.containing(projectileX, projectileY, projectileZ);
        FluidState fluid = entity.level().getFluidState(projectilePos);
        if (!fluid.is(FluidTags.WATER)) {
            return;
        }

        double waterSurfaceY = projectilePos.getY() + fluid.getHeight(entity.level(), projectilePos);
        if (projectileY < waterSurfaceY - 0.02D) {
            cir.setReturnValue(false);
        }
    }
}
