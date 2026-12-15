package grcmcs.minecraft.mods.pomkotsmechs.entity.misc;

import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/** 16 x 1 x 16 variant of the reusable elevator. */
public final class MiddleElevatorEntity extends GenericElevatorEntity {
    public MiddleElevatorEntity(EntityType<? extends LivingEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public double platformHorizontalCenterOffset() { return 0.0D; }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return EntityDimensions.fixed(16.0F, 1.0F);
    }

    @Override
    protected AABB makeBoundingBox(Vec3 position) {
        return new AABB(position.x - 8, position.y, position.z - 8,
                position.x + 8, position.y + 1, position.z + 8);
    }
}
