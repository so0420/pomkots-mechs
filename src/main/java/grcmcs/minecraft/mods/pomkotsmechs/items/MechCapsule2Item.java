package grcmcs.minecraft.mods.pomkotsmechs.items;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.Pmvc01Entity;
import grcmcs.minecraft.mods.pomkotsmechs.port.ItemNbt;
import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

public class MechCapsule2Item extends Item {
    public MechCapsule2Item(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(
            ItemStack ignoredStack,
            Player player,
            LivingEntity target,
            InteractionHand hand
    ) {
        if (!(target instanceof Pmvc01Entity mech)) {
            return InteractionResult.PASS;
        }

        ItemStack handStack = player.getItemInHand(hand);

        if (hasStoredMech(handStack)) {
            return InteractionResult.PASS;
        }

        if (!player.level().isClientSide()) {
            CompoundTag storedMech = MechCapsuleData.capture(mech);

            /*
             * 保存済みにする1個。
             *
             * copy()した時点では元のスタック数を引き継ぐので、
             * 必ず1個に設定する。
             */
            ItemStack savedCloner = handStack.copy();
            savedCloner.setCount(1);

            ItemNbt.edit(savedCloner, tag -> tag.put(
                    MechCapsuleData.TAG_STORED_MECH,
                    storedMech.copy()
            ));

            if (handStack.getCount() > 1) {
                /*
                 * 元の空クローナーから1個分を除いた残り。
                 */
                ItemStack remainingEmptyCloners = handStack.copy();
                remainingEmptyCloners.shrink(1);

                player.setItemInHand(hand, remainingEmptyCloners);

                if (!player.getInventory().add(savedCloner)) {
                    // PORT-NOTE(26.3): drop() now takes a Prediction (and swings the hand like vanilla extra-item drops).
                    player.drop(savedCloner, false, Prediction.PREDICTED);
                }
            } else {
                /*
                 * もともと1個だけなら、そのまま保存済みへ置き換える。
                 */
                player.setItemInHand(hand, savedCloner);
            }

            target.discard();

            player.getInventory().setChanged();

            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.containerMenu.broadcastChanges();
            }
        }

        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult use(
            Level level,
            Player player,
            InteractionHand hand
    ) {
        ItemStack stack = player.getItemInHand(hand);

        if (!hasStoredMech(stack)) {
            return InteractionResult.PASS;
        }

        HitResult hitResult = player.pick(
                20.0D,
                0.0F,
                false
        );

        if (!(hitResult instanceof BlockHitResult blockHitResult)) {
            return InteractionResult.PASS;
        }

        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.FAIL;
        }

        Vec3 hitPos = blockHitResult.getLocation();

        Vec3 spawnPos = hitPos.add(
                Vec3.atLowerCornerOf(
                        blockHitResult.getDirection().getUnitVec3i()
                ).scale(0.05D)
        );

        double dx = player.getX() - spawnPos.x;
        double dz = player.getZ() - spawnPos.z;

        float spawnYaw = (float) (
                Mth.atan2(dz, dx) * Mth.RAD_TO_DEG
        ) - 90.0F;

        CompoundTag storedMech = getStoredMech(stack);

        Optional<Entity> spawned = MechCapsuleData.spawn(
                serverLevel,
                storedMech,
                spawnPos,
                spawnYaw
        );

        if (spawned.isEmpty()) {
            /*
             * 生成失敗時はクローナーを消さない。
             */
            return InteractionResult.FAIL;
        }

        /*
         * 生成成功時だけ消費する。
         *
         * 保存時に必ず1個へ切り出しているので、
         * 通常はこの処理で手から完全に消える。
         */
        // FIX(26.3): addCooldown(ItemStack) resolves the group from the stack; after shrink the stack is empty (air),
        // so set the cooldown first (1.20.1 used addCooldown(this, 10)).
        player.getCooldowns().addCooldown(stack, 10);

        stack.shrink(1);

        return InteractionResult.SUCCESS;
    }

    @Override
    public Component getName(ItemStack stack) {
        Component baseName = super.getName(stack);

        if (!hasStoredMech(stack)) {
            return baseName;
        }

        return Component.empty()
                .append(baseName)
                .append(
                        Component.literal(
                                " (Saved)"
                        ).withStyle(ChatFormatting.GREEN)
                );
    }

    private void spawnStoredMech(
            ServerLevel level,
            ItemStack capsuleStack,
            Vec3 spawnPosition
    ) {
        if (!MechCapsule2Item.hasStoredMech(capsuleStack)) {
            return;
        }

        CompoundTag storedMech =
                MechCapsule2Item.getStoredMech(capsuleStack);

        MechCapsuleData.spawn(
                level,
                storedMech,
                spawnPosition,
                0
        ).ifPresent(spawned -> {
            // 生成成功後の演出など
            capsuleStack.shrink(1);
        });
    }

    public static boolean hasStoredMech(ItemStack stack) {
        // called per rendered frame, and the tag holds the whole saved mech
        CompoundTag root = ItemNbt.view(stack);

        return root != null
                && root.getCompound(
                MechCapsuleData.TAG_STORED_MECH
        ).isPresent();
    }

    public static CompoundTag getStoredMech(ItemStack stack) {
        CompoundTag root = ItemNbt.getOrNull(stack);

        if (root == null) {
            return new CompoundTag();
        }

        return root.getCompoundOrEmpty(
                MechCapsuleData.TAG_STORED_MECH
        );
    }

    public static void clearStoredMech(ItemStack stack) {
        CompoundTag root = ItemNbt.getOrNull(stack);

        if (root == null) {
            return;
        }

        root.remove(MechCapsuleData.TAG_STORED_MECH);

        if (root.isEmpty()) {
            ItemNbt.set(stack, null);
        } else {
            ItemNbt.set(stack, root);
        }
    }

    public static void saveMechToCard(Pmvc01Entity mech, ItemStack cardItem) {
        if (mech == null || cardItem.isEmpty()) return;

        // カードアイテムのNBTを準備
        CompoundTag cardTag = ItemNbt.get(cardItem);
        RegistryOps<Tag> ops = mech.registryAccess().createSerializationContext(NbtOps.INSTANCE);

        // MechのContainer内の全パーツをNBTとして保存
        ListTag itemList = new ListTag();

        for (int i = 0; i < mech.getContainerSize(); i++) {
            ItemStack stack = mech.getItem(i);
            if (!stack.isEmpty()) {
                CompoundTag stackTag = (CompoundTag) ItemStack.CODEC.encodeStart(ops, stack).getOrThrow();
                stackTag.putByte("Slot", (byte) i);
                itemList.add(stackTag);
            }
        }

        // Itemsとして保存
        cardTag.put("Items", itemList);
        cardTag.putString("StoredMechName", mech.getDisplayName().getString());
        cardTag.store("StoredMechUUID", UUIDUtil.CODEC, mech.getUUID());

        ItemNbt.set(cardItem, cardTag);
        // PORT-NOTE(26.3): 1.20.1 then called cardItem.save(cardTag), which wrote the stack's own id/Count/tag into
        // its (live) tag. Kept by merging the encoded stack (now id/count/components) into the custom data.
        if (ItemStack.CODEC.encodeStart(ops, cardItem).getOrThrow() instanceof CompoundTag encoded) {
            cardTag.merge(encoded);
            ItemNbt.set(cardItem, cardTag);
        }
    }

    public static void loadMechFromCard(ItemStack cardItem, Player player, Level level) {
        Pmvc01Entity mech = summonRobot(player, level);

        if (cardItem.isEmpty() || mech == null) return;

        CompoundTag cardTag = ItemNbt.getOrNull(cardItem);

        if (cardTag == null || cardTag.getList("Items").isEmpty()) return;

        ListTag itemList = cardTag.getListOrEmpty("Items");
        RegistryOps<Tag> ops = level.registryAccess().createSerializationContext(NbtOps.INSTANCE);

        // 一旦Mechのスロットをクリア
        for (int i = 0; i < mech.getContainerSize(); i++) {
            mech.setItem(i, ItemStack.EMPTY);
        }

        // カードのデータから再生成
        for (Tag base : itemList) {
            CompoundTag stackTag = (CompoundTag) base;
            int slot = stackTag.getByteOr("Slot", (byte) 0) & 255;

            ItemStack stack = ItemStack.OPTIONAL_CODEC.parse(ops, stackTag).result().orElse(ItemStack.EMPTY);

            if (!stack.isEmpty() && slot < mech.getContainerSize()) {
                mech.setItem(slot, stack);
            }
        }

        mech.setChanged();
    }

    private static Pmvc01Entity summonRobot(Player player, Level world) {
        Pmvc01Entity robot = new Pmvc01Entity(PomkotsMechs.PMVC01.get(), world);
        robot.snapTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
        world.addFreshEntity(robot);

        return robot;
    }
}
