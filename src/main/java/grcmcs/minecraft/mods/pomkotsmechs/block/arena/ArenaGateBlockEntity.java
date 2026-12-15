package grcmcs.minecraft.mods.pomkotsmechs.block.arena;

import net.minecraft.world.entity.EntitySpawnReason;
import grcmcs.minecraft.mods.pomkotsmechs.port.NbtBridge;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.misc.ElevatorEntity;
import grcmcs.minecraft.mods.pomkotsmechs.util.Utils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;

public class ArenaGateBlockEntity
        extends BlockEntity {

    public ArenaGateBlockEntity(
            BlockPos pos,
            BlockState state
    ) {
        super(
                PomkotsMechs.ARENA_GATE_BLOCK_ENTITY.get(),
                pos,
                state
        );
    }

    public static void tick(
            Level level,
            BlockPos pos,
            BlockState state,
            ArenaGateBlockEntity be
    ) {
        if (level.isClientSide() || Utils.isMapEditingMode(level)) {
            return;
        }

        if (level.getGameTime() % 200 != 0) {
            return;
        }

        be.ensureElevator();
    }

    public void ensureElevator() {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        Entity entity = null;

        if (elevatorUuid != null) {
            entity = serverLevel.getEntity(elevatorUuid);
        }

        if (entity instanceof ElevatorEntity) {
            return;
        }

        spawnElevator(
                serverLevel
        );
    }

    public ElevatorEntity getElevator() {
        if (!(level instanceof ServerLevel serverLevel)) {
            return null;
        }

        Entity entity = null;

        if (elevatorUuid != null) {
            entity = serverLevel.getEntity(elevatorUuid);
        }

        if (entity instanceof ElevatorEntity e) {
            return e;
        }

        return null;
    }

    public ElevatorEntity refreshElevator() {
        if (!(level instanceof ServerLevel serverLevel)) {
            return null;
        }

        if (elevatorUuid != null) {
            Entity entity = serverLevel.getEntity(elevatorUuid);
            if (entity instanceof ElevatorEntity) {
                entity.discard();
                elevatorUuid = null;
            }
        }

        return spawnElevator(
                serverLevel
        );
    }

    private ElevatorEntity spawnElevator(
            ServerLevel level
    ) {
        ElevatorEntity elevator =
                PomkotsMechs.ELEVATOR
                        .get()
                        .create(level, EntitySpawnReason.MOB_SUMMONED);

        if (elevator == null) {
            return null;
        }

        elevator.snapTo(
                worldPosition.getX() + 0.5,
                worldPosition.getY() + 1.2,
                worldPosition.getZ() + 0.5
        );

        var src = this.getBlockPos();
        var dstR = this.relativeDstBlockPos;

        elevator.setSrcBlockPos(src.above(1));
        elevator.setDstBlockPos(new BlockPos(src.getX() + dstR.getX(), src.getY() + dstR.getY(), src.getZ() + dstR.getZ()));
        elevator.setMode(ElevatorEntity.Mode.IDLE);
        elevator.setFixedYaw(getBlockYaw());

        level.addFreshEntity(elevator);
        elevatorUuid = elevator.getUUID();

        setChanged();

        return elevator;
    }

    private UUID elevatorUuid = null;
    private BlockPos relativeDstBlockPos = BlockPos.ZERO;

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        CompoundTag tag = new CompoundTag();

        if (elevatorUuid != null) {
            tag.store(PomkotsMechs.nbtName("ElevatorUuid"), UUIDUtil.CODEC, elevatorUuid);
        }

        Utils.saveBlockPos(tag, "Dst", relativeDstBlockPos);
        NbtBridge.putAll(output, tag);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        CompoundTag tag = NbtBridge.toTag(input);

        String nbtName = PomkotsMechs.nbtName("ElevatorUuid");
        if (tag.read(nbtName, UUIDUtil.CODEC).isPresent()) {
            elevatorUuid = tag.read(nbtName, UUIDUtil.CODEC).orElseThrow();
        }

        relativeDstBlockPos = Utils.loadBlockPos("Dst", tag);
    }


    private float getBlockYaw() {
        var state = this.getBlockState();
        Direction facing = state.getValue(ArenaGateBlock.FACING);

        return switch (facing) {
            case SOUTH -> 0F;
            case WEST  -> 90F;
            case NORTH -> 180F;
            case EAST  -> -90F;
            default    -> 0F;
        };
    }

    private void rotateEntity(Entity ent, float yaw) {
        ent.setYRot(yaw);
        ent.yRotO = yaw;
        ent.setYHeadRot(yaw);
        ent.setYBodyRot(yaw);
    }
}
