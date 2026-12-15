package grcmcs.minecraft.mods.pomkotsmechs.block;

import grcmcs.minecraft.mods.pomkotsmechs.port.NbtBridge;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.util.Utils;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

public class CommandExecutorBlockEntity extends BlockEntity {
    private boolean executed = false;;
    private String command = ""; // デフォルト

    public CommandExecutorBlockEntity(BlockPos pos, BlockState state) {
        super(PomkotsMechs.ENTITY_COMMAND_EXECUTOR_BLOCK.get(), pos, state);
    }
    public static void tick(Level level, BlockPos pos, BlockState state, CommandExecutorBlockEntity be) {
        if (be.executed || be.command == null || be.command.isEmpty() || Utils.isMapEditingMode(level)) return;

        // コマンド実行
        CommandSourceStack source = new CommandSourceStack(
                CommandSource.NULL,
                Vec3.atCenterOf(pos),
                Vec2.ZERO,
                (ServerLevel) level,
                LevelBasedPermissionSet.GAMEMASTER, // 権限レベル
                Component.literal("command_block_once"),
                level.getServer()
        );

        try {
            level.getServer().getCommands().performPrefixedCommand(source, be.command);
        } catch (Exception e) {
            PomkotsMechs.LOGGER.error("Failed to execute command: {}", be.command, e);
        }

        // 一度だけ実行した印としてフラグを立てる
        be.executed = true;
        be.setChanged();

        // 自壊
        level.removeBlock(pos, false);
    }

    // --- NBT保存・読み込み ---
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        CompoundTag tag = new CompoundTag();
        tag.putBoolean(PomkotsMechs.nbtName("CommandExecutorExecuted"), executed);
        if (!command.isEmpty()) tag.putString(PomkotsMechs.nbtName("CommandExecutorCommand"), command);
        NbtBridge.putAll(output, tag);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        CompoundTag tag = NbtBridge.toTag(input);
        executed = tag.getBooleanOr(PomkotsMechs.nbtName("CommandExecutorExecuted"), false);
        if (tag.contains(PomkotsMechs.nbtName("CommandExecutorCommand"))) {
            command = tag.getStringOr(PomkotsMechs.nbtName("CommandExecutorCommand"), "");
        }
    }
}