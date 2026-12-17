package grcmcs.minecraft.mods.pomkotsmechs.block;

import grcmcs.minecraft.mods.pomkotsmechs.port.NbtBridge;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;

import java.util.UUID;

public class PersonalPomkotsCubeBlockEntity extends ChestBlockEntity implements GeoBlockEntity {
    public static final int CONTAINER_SIZE = 54;
    private static final String OWNER_TAG = PomkotsMechs.nbtName("PersonalPomkotsCubeOwner");

    private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);
    private NonNullList<ItemStack> items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
    private UUID ownerUuid;
    private float previousOpenness;

    public PersonalPomkotsCubeBlockEntity(BlockPos pos, BlockState state) {
        this(PomkotsMechs.PERSONAL_POMKOTS_CUBE_BLOCK_ENTITY.get(), pos, state);
    }

    protected PersonalPomkotsCubeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public int getContainerSize() {
        return CONTAINER_SIZE;
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return this.items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    // FIX(26.3): BlockItem.place loads block_entity_data (our 54 slots) and then applies the item components, where
    // BaseContainerBlockEntity copies DataComponents.CONTAINER (EMPTY when absent) over the items. A cube picked up with
    // the spanner carries its items only in block_entity_data, as in 1.20.1, so keep them when the stack has no
    // container component.
    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        boolean hasContainer = components.get(DataComponents.CONTAINER) != null;
        // copyInto() overwrites the list in place, so keep a copy of the loaded stacks
        NonNullList<ItemStack> loaded = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
        for (int i = 0; i < CONTAINER_SIZE && i < this.items.size(); i++) {
            loaded.set(i, this.items.get(i));
        }
        super.applyImplicitComponents(components);
        if (!hasContainer) {
            this.items = loaded;
        }
    }

    public boolean isOwner(Player player) {
        return this.ownerUuid != null && this.ownerUuid.equals(player.getUUID());
    }

    public void setOwnerIfAbsent(UUID ownerUuid) {
        if (this.ownerUuid == null) {
            this.ownerUuid = ownerUuid;
            this.setChanged();
        }
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.pomkotsmechs.personal_pomkots_cube");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        if (!this.isOwner(player) || !canOpen(player)) {
            return null;
        }
        this.unpackLootTable(player);
        return ChestMenu.sixRows(id, inventory, this);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        CompoundTag tag = new CompoundTag();
        // ChestBlockEntity normally owns a 27-slot list. Persist our 54-slot list
        // explicitly so the BlockEntityTag carried by the item contains every slot.
        ContainerHelper.saveAllItems(output, this.items);
        if (this.ownerUuid != null) {
            tag.store(OWNER_TAG, UUIDUtil.CODEC, this.ownerUuid);
        }
        NbtBridge.putAll(output, tag);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        this.items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
        super.loadAdditional(input);
        CompoundTag tag = NbtBridge.toTag(input);
        ContainerHelper.loadAllItems(input, this.items);
        this.ownerUuid = tag.read(OWNER_TAG, UUIDUtil.CODEC).isPresent() ? tag.read(OWNER_TAG, UUIDUtil.CODEC).orElseThrow() : null;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<PersonalPomkotsCubeBlockEntity>("base_controller", 0, event -> {
            float openness = event.animatable().getOpenNess(event.renderState().getPartialTick());
            float oldOpenness = this.previousOpenness;
            this.previousOpenness = openness;

            if (oldOpenness == 0.0F && openness > 0.0F) {
                return event.setAndContinue(RawAnimation.begin()
                        .thenPlayAndHold("animation.pomkotscube.open"));
            }
            if (oldOpenness == 1.0F && openness < 1.0F) {
                return event.setAndContinue(RawAnimation.begin()
                        .thenPlayAndHold("animation.pomkotscube.close"));
            }
            return PlayState.CONTINUE;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.animationCache;
    }
}
