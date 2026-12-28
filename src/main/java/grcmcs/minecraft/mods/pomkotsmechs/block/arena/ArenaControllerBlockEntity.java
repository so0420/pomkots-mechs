package grcmcs.minecraft.mods.pomkotsmechs.block.arena;

import net.minecraft.world.entity.EntitySpawnReason;
import grcmcs.minecraft.mods.pomkotsmechs.port.NbtBridge;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.npc.ArenaReceptionistEntity;
import grcmcs.minecraft.mods.pomkotsmechs.misc.arena.core.ArenaLayout;
import grcmcs.minecraft.mods.pomkotsmechs.misc.arena.core.ArenaManager;
import grcmcs.minecraft.mods.pomkotsmechs.util.Utils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public class ArenaControllerBlockEntity
        extends BlockEntity {

    private String arenaId = ArenaManager.DEFAULT_ARENA_ID;

    private UUID receptionistUuid;

    public ArenaControllerBlockEntity(
            BlockPos pos,
            BlockState state
    ) {
        super(
                PomkotsMechs.ARENA_CONTROLLER_BLOCK_ENTITY.get(),
                pos,
                state
        );
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        CompoundTag tag = new CompoundTag();

        tag.putString(
                "ArenaId",
                arenaId
        );

        if (receptionistUuid != null) {
            tag.store("ReceptionistUuid", UUIDUtil.CODEC, receptionistUuid);
        }
        NbtBridge.putAll(output, tag);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        CompoundTag tag = NbtBridge.toTag(input);

        arenaId =
                tag.getStringOr(
                        "ArenaId", ""
                );

        if (tag.read(
                "ReceptionistUuid"
        , UUIDUtil.CODEC).isPresent()) {
            receptionistUuid =
                    tag.read(
                            "ReceptionistUuid"
                    , UUIDUtil.CODEC).orElseThrow();
        }
    }

    public static void tick(
            Level level,
            BlockPos pos,
            BlockState state,
            ArenaControllerBlockEntity be
    ) {
        if (level.isClientSide() || Utils.isMapEditingMode(level)) {
            return;
        }

        if (level.getGameTime() % 200 != 0) {
            return;
        }

        be.ensureReceptionist();
    }

    public void ensureReceptionist() {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        ArenaManager.ensureArena(serverLevel.getServer(), arenaId, GlobalPos.of(serverLevel.dimension(), this.getBlockPos()));

        Entity entity = null;
        if (receptionistUuid != null) {
            entity =
                    serverLevel.getEntity(
                            receptionistUuid
                    );
        }

        if (entity instanceof ArenaReceptionistEntity) {
            return;
        }

        spawnReceptionist(
                serverLevel
        );
    }

    private void spawnReceptionist(
            ServerLevel level
    ) {

        ArenaReceptionistEntity npc =
                PomkotsMechs.ARENA_RECEP
                        .get()
                        .create(level, EntitySpawnReason.MOB_SUMMONED);

        if (npc == null) {
            return;
        }

        npc.snapTo(
                worldPosition.getX() + 0.5,
                worldPosition.getY() + 1,
                worldPosition.getZ() + 0.5
        );

        npc.setArenaId(
                arenaId
        );

        level.addFreshEntity(
                npc
        );

        receptionistUuid =
                npc.getUUID();

        setChanged();
    }

    public ArenaLayout scanLayout() {
        ArenaLayout layout =
                new ArenaLayout();

        BlockPos center =
                getBlockPos();

        int radius = 300;
        int minX = center.getX() - radius, maxX = center.getX() + radius;
        int minY = center.getY() - 16, maxY = center.getY() + 40;
        int minZ = center.getZ() - radius, maxZ = center.getZ() + radius;

        // Every chunk in range gets loaded, but only sections that can hold an arena block are read.
        List<BlockPos> found = new ArrayList<>();
        for (int chunkZ = minZ >> 4; chunkZ <= maxZ >> 4; chunkZ++) {
            for (int chunkX = minX >> 4; chunkX <= maxX >> 4; chunkX++) {
                if (!ChunkPos.isValid(chunkX, chunkZ)) {
                    continue;
                }
                LevelChunk chunk = level.getChunk(chunkX, chunkZ);
                for (int y = Math.max(minY, level.getMinY()); y <= Math.min(maxY, level.getMaxY()); y = (y | 15) + 1) {
                    LevelChunkSection section = chunk.getSection(chunk.getSectionIndex(y));
                    // Debug worlds do not take their block states from the sections.
                    if (!level.isDebug()
                            && (section.hasOnlyAir() || !section.maybeHas(ArenaControllerBlockEntity::isLayoutBlock))) {
                        continue;
                    }
                    for (BlockPos pos : BlockPos.betweenClosed(
                            Math.max(minX, chunkX << 4), y, Math.max(minZ, chunkZ << 4),
                            Math.min(maxX, (chunkX << 4) + 15), Math.min(maxY, y | 15), Math.min(maxZ, (chunkZ << 4) + 15)
                    )) {
                        if (isLayoutBlock(chunk.getBlockState(pos))) {
                            found.add(pos.immutable());
                        }
                    }
                }
            }
        }

        // Gate numbers and "the last anchor wins" depend on this order (that of BlockPos.betweenClosed).
        found.sort(Comparator.<BlockPos>comparingInt(BlockPos::getZ)
                .thenComparingInt(BlockPos::getY)
                .thenComparingInt(BlockPos::getX));

        for (BlockPos pos : found) {
            BlockState state =
                    level.getBlockState(pos);

            if (state.is(
                    PomkotsMechs.ARENA_GATE_BLOCK.get()
            )) {
                layout.getGates()
                        .add(pos);
            }

            if (state.is(
                    PomkotsMechs.ARENA_BATTLEFIELD_ANCHOR_BLOCK.get()
            )) {
                layout.setBattleAnchor(
                        pos
                );
            }

            if (state.is(
                    PomkotsMechs.ARENA_TELEPORT_BLOCK.get()
            )) {
                layout.setTeleportPos(
                        pos
                );
            }
        }

        return layout;
    }

    private static boolean isLayoutBlock(BlockState state) {
        return state.is(PomkotsMechs.ARENA_GATE_BLOCK.get())
                || state.is(PomkotsMechs.ARENA_BATTLEFIELD_ANCHOR_BLOCK.get())
                || state.is(PomkotsMechs.ARENA_TELEPORT_BLOCK.get());
    }
}
