package grcmcs.minecraft.mods.pomkotsmechs.items;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.Pmv01Entity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.PomkotsVehicleBase;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.Pmvc01Entity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.turret.Pmvt01Entity;
import grcmcs.minecraft.mods.pomkotsmechs.port.ItemNbt;
import grcmcs.minecraft.mods.pomkotsmechs.util.Utils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.function.Consumer;

public class KeycardItem extends Item {

    public static final String NBT_MECH_UUID = PomkotsMechs.nbtName("MechUUID");
    public static final String NBT_MECH_NAME = PomkotsMechs.nbtName("MechNAME");

    public KeycardItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack itemStack, Player player, LivingEntity target, InteractionHand interactionHand) {
        Level level = player.level();

        if (level instanceof ServerLevel serverLevel && target instanceof Pmvc01Entity mech) {
            if (isTargetMech(mech, itemStack, serverLevel)) {
                if (mech.isLocked()) {
                    player.sendSystemMessage(Utils.string2Component("{text.pomkotsmechs.messages.pmvc01.unlock}"));

                } else {
                    player.sendSystemMessage(Utils.string2Component("{text.pomkotsmechs.messages.pmvc01.lock}"));

                }
                mech.setLocked(!mech.isLocked());
            }
        }

        return InteractionResult.SUCCESS;
    }

    public boolean isTargetMech(Pmvc01Entity mech, ItemStack stack, Level level) {
        CompoundTag tag = ItemNbt.getOrNull(stack);
        if (tag == null || !tag.contains(NBT_MECH_UUID) || !(level instanceof ServerLevel sl)) {
            return false;
        } else {
            var uuid = tag.read(NBT_MECH_UUID, UUIDUtil.CODEC).orElseThrow();
            return uuid.equals(mech.getUUID());
        }
    }

    public void setMech(ItemStack stack, Pmvc01Entity mech, Level level) {
        var tag = ItemNbt.get(stack);
        tag.store(NBT_MECH_UUID, UUIDUtil.CODEC, mech.getUUID());

        if (mech.hasCustomName()) {
            tag.putString(NBT_MECH_NAME, mech.getCustomName().getString());
        }

        ItemNbt.set(stack, tag);
    }

    public static UUID getMechUuid(ItemStack stack) {
        CompoundTag tag = ItemNbt.getOrNull(stack);
        if (tag != null && tag.contains(NBT_MECH_UUID)) {
            return tag.read(NBT_MECH_UUID, UUIDUtil.CODEC).orElseThrow();
        }

        return null;
    }

    public static String getMechName(ItemStack stack) {
        CompoundTag tag = ItemNbt.getOrNull(stack);
        if (tag != null && tag.contains(NBT_MECH_NAME)) {
            String name = tag.getStringOr(NBT_MECH_NAME, "");
            if (!name.isEmpty()) {
                return name;
            }
        }

        return "NO_NAME";
    }

    @Override
    public void appendHoverText(
            @NotNull ItemStack stack,
            TooltipContext context,
            TooltipDisplay display,
            Consumer<Component> tooltip,
            @NotNull TooltipFlag flag
    ) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        tooltip.accept(
                Component.literal(
                        "Mech Name : " + getMechName(stack)
                )
        );
    }
}
