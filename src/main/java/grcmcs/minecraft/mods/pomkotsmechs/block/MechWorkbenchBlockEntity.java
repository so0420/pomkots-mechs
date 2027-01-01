package grcmcs.minecraft.mods.pomkotsmechs.block;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Marks the workbench a mech menu was opened from; the jobs it starts run on the mech (MechMaintenance). */
public class MechWorkbenchBlockEntity extends BlockEntity {
    public MechWorkbenchBlockEntity(BlockPos pos, BlockState state) {
        super(PomkotsMechs.MECH_WORKBENCH_BLOCK_ENTITY.get(), pos, state);
    }
}
