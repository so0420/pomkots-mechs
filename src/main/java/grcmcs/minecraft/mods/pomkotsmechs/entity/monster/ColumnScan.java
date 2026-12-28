package grcmcs.minecraft.mods.pomkotsmechs.entity.monster;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

/** Walks down one block column without touching the air in it. */
public final class ColumnScan {
    private ColumnScan() {
    }

    /**
     * Highest y in {@code [downTo, from]} whose block is not air, or {@code downTo - 1} when there is none.
     * Loads the chunk exactly when {@link Level#getBlockState} would for one of these positions.
     */
    public static int firstNonAir(Level level, int x, int z, int from, int downTo) {
        int top = Math.min(from, level.getMaxY());
        int bottom = Math.max(downTo, level.getMinY());
        if (top < bottom || !ChunkPos.isValid(x >> 4, z >> 4)) {
            return downTo - 1;
        }

        LevelChunk chunk = level.getChunk(x >> 4, z >> 4);
        boolean debug = level.isDebug(); // block states do not come from the sections there
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, top, z);
        int y = top;
        while (y >= bottom) {
            if (!debug && chunk.getSection(chunk.getSectionIndex(y)).hasOnlyAir()) {
                y = (y & ~15) - 1;
            } else if (!chunk.getBlockState(pos.setY(y)).isAir()) {
                return y;
            } else {
                y--;
            }
        }
        return downTo - 1;
    }
}
