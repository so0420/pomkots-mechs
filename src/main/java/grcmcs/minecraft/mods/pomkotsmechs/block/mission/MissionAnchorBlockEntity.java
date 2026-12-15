package grcmcs.minecraft.mods.pomkotsmechs.block.mission;

import grcmcs.minecraft.mods.pomkotsmechs.port.NbtBridge;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class MissionAnchorBlockEntity extends BlockEntity {
    public static final String NBT_ANCHOR_ID = PomkotsMechs.nbtName("MissionAnchorId");
    private String anchorId = "";

    public MissionAnchorBlockEntity(BlockPos pos, BlockState state) {
        super(PomkotsMechs.MISSION_ANCHOR_BLOCK_ENTITY.get(), pos, state);
    }

    public String anchorId() {
        return anchorId;
    }

    public void setAnchorId(String anchorId) {
        this.anchorId = anchorId == null ? "" : anchorId.trim();
        setChanged();
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        CompoundTag tag = new CompoundTag();
        tag.putString(NBT_ANCHOR_ID, anchorId);
        NbtBridge.putAll(output, tag);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        CompoundTag tag = NbtBridge.toTag(input);
        anchorId = tag.getStringOr(NBT_ANCHOR_ID, "").trim();
    }
}
