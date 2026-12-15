package grcmcs.minecraft.mods.pomkotsmechs.block;

import grcmcs.minecraft.mods.pomkotsmechs.port.NbtBridge;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.util.Utils;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.Mirror;

import java.util.Optional;

public class StructureSpawnerBlockEntity extends BlockEntity {
    private boolean generated = false;
    private String structureId = ""; // デフォルト

    public StructureSpawnerBlockEntity(BlockPos pos, BlockState state) {
        super(PomkotsMechs.STRUCTURE_SPAWNER_BLOCK_ENTITY.get(), pos, state);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        CompoundTag tag = NbtBridge.toTag(input);
        if (tag.contains(PomkotsMechs.nbtName("StructureId"))) {
            structureId = tag.getStringOr(PomkotsMechs.nbtName("StructureId"), "");
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        CompoundTag tag = new CompoundTag();
        tag.putString(PomkotsMechs.nbtName("StructureId"), structureId);
        NbtBridge.putAll(output, tag);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, StructureSpawnerBlockEntity be) {
        if (level.isClientSide() || be.generated || "".equals(be.structureId) || Utils.isMapEditingMode(level)) return;

        ServerLevel serverLevel = (ServerLevel) level;
        StructureTemplateManager manager = serverLevel.getStructureTemplateManager();
        Optional<StructureTemplate> templateOpt = manager.get(Identifier.parse(be.structureId));

        if (templateOpt.isPresent()) {
            StructureTemplate template = templateOpt.get();
            StructurePlaceSettings settings = new StructurePlaceSettings()
                    .setMirror(Mirror.NONE)
                    .setRotation(Rotation.NONE)
                    .setIgnoreEntities(false);

            template.placeInWorld(serverLevel, pos, pos, settings, serverLevel.getRandom(), 2);
        }

        be.generated = true;
//        level.removeBlock(pos, false);
    }
}