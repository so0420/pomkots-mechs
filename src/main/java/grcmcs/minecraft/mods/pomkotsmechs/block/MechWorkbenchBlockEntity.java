package grcmcs.minecraft.mods.pomkotsmechs.block;

import grcmcs.minecraft.mods.pomkotsmechs.port.NbtBridge;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.Pmvc01Entity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class MechWorkbenchBlockEntity extends BlockEntity {
    private List<UUID> repairingMechList = new ArrayList<>();

    public MechWorkbenchBlockEntity(BlockPos pos, BlockState state) {
        super(PomkotsMechs.MECH_WORKBENCH_BLOCK_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MechWorkbenchBlockEntity be) {
        be.tick();
    }

    private long currentTick = 0;

    public void tick() {
        if (this.level instanceof ServerLevel sLevel
                && !repairingMechList.isEmpty()
                && currentTick++ % 20 == 0) {
            BlockPos pos = this.getBlockPos();

            repairingMechList.removeIf(uuid -> {
                Pmvc01Entity mech = (Pmvc01Entity) sLevel.getEntity(uuid);
                boolean flag = mech == null || !mech.isAlive() || mech.getMaxHealth() == mech.getHealth() || mech.distanceToSqr(pos.getX(), pos.getY(), pos.getZ()) > 50;

                if (!flag) {
                    mech.healWithEffect(sLevel, 10);
                }

                return flag;
            });
        }
    }

    public void startMechRepair(Pmvc01Entity mech) {
        if (this.level instanceof ServerLevel sLevel) {
            repairingMechList.add(mech.getUUID());
        }
    }

    @Override
    public void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        CompoundTag tag = new CompoundTag();

        ListTag list = new ListTag();
        for (UUID uuid : repairingMechList) {
            list.add(new IntArrayTag(UUIDUtil.uuidToIntArray(uuid)));
        }
        tag.put(PomkotsMechs.nbtName("RepairingMechList"), list);
        NbtBridge.putAll(output, tag);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        CompoundTag tag = NbtBridge.toTag(input);

        repairingMechList.clear();
        ListTag list = (ListTag) tag.get(PomkotsMechs.nbtName("RepairingMechList"));

        if (list != null) {
            for (Tag t : list) {
                repairingMechList.add(UUIDUtil.uuidFromIntArray(((IntArrayTag) t).getAsIntArray()));
            }
        }
    }
}
