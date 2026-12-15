package grcmcs.minecraft.mods.pomkotsmechs.block;

import grcmcs.minecraft.mods.pomkotsmechs.port.NbtBridge;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

public class PlaceHolderBlockEntity extends BlockEntity {
    public PlaceHolderBlockEntity(BlockPos pos, BlockState state) {
        super(PomkotsMechs.PLACE_HOLDER_BLOCK_ENTITY.get(), pos, state);
    }

    private boolean dummyFlag = false;

    @Override
    public void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        CompoundTag tag = new CompoundTag();
        tag.putBoolean(PomkotsMechs.nbtName("PlaceHolderDummy"), true);
        NbtBridge.putAll(output, tag);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        CompoundTag tag = NbtBridge.toTag(input);
        this.dummyFlag = tag.getBooleanOr(PomkotsMechs.nbtName("PlaceHolderDummy"), false);
    }
}