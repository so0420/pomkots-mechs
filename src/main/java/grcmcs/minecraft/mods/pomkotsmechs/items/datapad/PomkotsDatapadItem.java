package grcmcs.minecraft.mods.pomkotsmechs.items.datapad;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.gui.datapad.DataPadMenu;
import grcmcs.minecraft.mods.pomkotsmechs.items.KeycardItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.radar.RadarTarget;
import grcmcs.minecraft.mods.pomkotsmechs.misc.arena.core.ArenaManager;
import grcmcs.minecraft.mods.pomkotsmechs.port.ItemNbt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

public class PomkotsDatapadItem extends Item {

    private static final String TAG_RADAR_TARGETS = PomkotsMechs.nbtName("RadarTargets");
    private static final String TAG_RADAR_SELECTED_INDEX = PomkotsMechs.nbtName("RadarSelectedIndex");

    private static final String TAG_ARENA = PomkotsMechs.nbtName("Arena");

    private static final String TAG_ARENA_REQUESTS = "Requests";
    private static final String TAG_RETURN_LOCATION = "ReturnLocation";
    private static final String TAG_REQUEST_UUID = "RequestUuid";
    private static final String TAG_CHALLENGER_UUID = "ChallengerUuid";
    private static final String TAG_ARENA_ID = "ArenaId";
    private static final String TAG_REGISTERED_ARENAS = "RegisteredArenas";

    private static final String TAG_RETURN_DIMENSION = "Dimension";
    private static final String TAG_RETURN_X = "X";
    private static final String TAG_RETURN_Y = "Y";
    private static final String TAG_RETURN_Z = "Z";

    private static final String TAG_KEY_CARDS =
            PomkotsMechs.nbtName("KeyCards");

    private static final String TAG_KEY_CARD_ITEMS =
            "Items";

    public static final int MAX_KEYCARD_SLOTS = 8;

    public PomkotsDatapadItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide()) {
            player.openMenu(
                    new SimpleMenuProvider(
                            (id, inv, p) ->
                                    new DataPadMenu(
                                            id,
                                            inv,
                                            p,
                                            p.getItemInHand(hand)),
                            Component.literal("Pomkots Datapad")
                    )
            );
        }
        return InteractionResult.SUCCESS;
    }

    //=============================================================
    // KeyCard関連
    //=============================================================

    // PORT-NOTE(26.3): item NBT is a copied custom_data component now, so the old "get the live sub-tag and
    // mutate it" helpers became edit helpers that write the sub-tag back.
    private static void editKeyCardTag(
            ItemStack datapad,
            Consumer<CompoundTag> editor
    ) {
        ItemNbt.edit(datapad, root -> {
            CompoundTag keyCardTag =
                    root.getCompoundOrEmpty(
                            TAG_KEY_CARDS
                    );

            editor.accept(keyCardTag);

            root.put(
                    TAG_KEY_CARDS,
                    keyCardTag
            );
        });
    }

    // PORT-NOTE(26.3): stack.save(tag) / ItemStack.of(tag) became ItemStack.OPTIONAL_CODEC. These static helpers have
    // no level at hand, so plain NbtOps is used (item id, count and non-registry components such as custom_data).
    static CompoundTag saveStack(ItemStack stack) {
        return ItemStack.OPTIONAL_CODEC.encodeStart(NbtOps.INSTANCE, stack).result()
                .filter(CompoundTag.class::isInstance)
                .map(CompoundTag.class::cast)
                .orElseGet(CompoundTag::new);
    }

    static ItemStack loadStack(CompoundTag tag) {
        return ItemStack.OPTIONAL_CODEC.parse(NbtOps.INSTANCE, tag).result().orElse(ItemStack.EMPTY);
    }


    public static int getKeyCardNum(
            ItemStack datapad
    ) {
        CompoundTag root =
                ItemNbt.getOrNull(datapad);

        if (root == null
                || root.getCompound(TAG_KEY_CARDS).isEmpty()) {
            return 0;
        }

        CompoundTag keyCardTag =
                root.getCompoundOrEmpty(
                        TAG_KEY_CARDS
                );

        ListTag list =
                keyCardTag.getListOrEmpty(
                        TAG_KEY_CARD_ITEMS
                );


        int num = 0;

        for (int i = 0;
             i < list.size()
                     && i < MAX_KEYCARD_SLOTS;
             i++) {

            if (loadStack(
                    list.getCompoundOrEmpty(i)
            ).getItem() instanceof KeycardItem) {
                num++;
            }
        }

        return num;
    }

    public static SimpleContainer createKeyCardContainer(
            ItemStack datapad
    ) {
        SimpleContainer container =
                new SimpleContainer(
                        MAX_KEYCARD_SLOTS
                );

        CompoundTag root =
                ItemNbt.getOrNull(datapad);

        if (root == null
                || root.getCompound(TAG_KEY_CARDS).isEmpty()) {

            return container;
        }

        CompoundTag keyCardTag =
                root.getCompoundOrEmpty(
                        TAG_KEY_CARDS
                );

        ListTag list =
                keyCardTag.getListOrEmpty(
                        TAG_KEY_CARD_ITEMS
                );

        for (int i = 0;
             i < list.size()
                     && i < MAX_KEYCARD_SLOTS;
             i++) {

            container.setItem(
                    i,
                    loadStack(
                            list.getCompoundOrEmpty(i)
                    )
            );
        }

        return container;
    }

    public static void saveKeyCardContainer(
            ItemStack datapad,
            Container container
    ) {
        ListTag list =
                new ListTag();

        for (int i = 0;
             i < container.getContainerSize();
             i++) {

            ItemStack stack =
                    container.getItem(i);

            if (stack.isEmpty()) {
                continue;
            }

            CompoundTag itemTag =
                    saveStack(stack);

            list.add(itemTag);
        }

        editKeyCardTag(
                datapad,
                keyCardTag -> keyCardTag.put(
                        TAG_KEY_CARD_ITEMS,
                        list
                )
        );
    }

    //=============================================================
    // Radar関連
    //=============================================================

    public static void addTarget(ItemStack stack, RadarTarget target) {
        var targets = getTargets(stack);


        for (int i = 0; i < targets.size(); i++) {
            RadarTarget t = targets.get(i);

            if (t.label().equals(target.label())) {
                setSelectedIndex(stack, i);
                return;
            }
        }

        targets.add(target);
        setTargets(stack, targets);
        setSelectedIndex(stack, targets.size() - 1);
    }

    public static List<RadarTarget> getTargets(ItemStack stack) {
        ListTag list = ItemNbt.get(stack).getListOrEmpty(TAG_RADAR_TARGETS);
        List<RadarTarget> result = new ArrayList<>();

        for (Tag tag : list) {
            result.add(RadarTarget.fromNbt((CompoundTag) tag));
        }
        return result;
    }

    public static void setTargets(ItemStack stack, List<RadarTarget> targets) {
        ListTag list = new ListTag();
        for (RadarTarget t : targets) list.add(RadarTarget.toNbt(t));
        ItemNbt.edit(stack, tag -> tag.put(TAG_RADAR_TARGETS, list));
    }

    public static int getSelectedIndex(ItemStack stack) {
        return ItemNbt.get(stack).getIntOr(TAG_RADAR_SELECTED_INDEX, 0);
    }

    public static void setSelectedIndex(ItemStack stack, int index) {
        ItemNbt.edit(stack, tag -> tag.putInt(TAG_RADAR_SELECTED_INDEX, index));
    }

    public static Optional<RadarTarget> getActiveTarget(ItemStack stack) {
        var targets = getTargets(stack);
        if (targets.isEmpty()) return Optional.empty();
        int idx = Mth.clamp(getSelectedIndex(stack), 0, targets.size() - 1);
        return Optional.of(targets.get(idx));
    }

    //=============================================================
    // Arena関連
    //=============================================================

    private static CompoundTag getArenaTag(
            CompoundTag root
    ) {
        if (root.getCompound(TAG_ARENA).isEmpty()) {

            root.put(
                    TAG_ARENA,
                    new CompoundTag()
            );
        }

        return root.getCompoundOrEmpty(
                TAG_ARENA
        );
    }

    public record ArenaRequestInfo(
            UUID requestUuid,
            UUID challengerUuid,
            String arenaId
    ) {
    }

    public static void addArenaRequest(
            ItemStack datapad,
            UUID challengerUuid,
            UUID requestUuid,
            String arenaId
    ) {
        CompoundTag root =
                ItemNbt.get(datapad);

        CompoundTag arenaTag =
                getArenaTag(root);

        ListTag requests =
                arenaTag.getListOrEmpty(
                        TAG_ARENA_REQUESTS
                );

        CompoundTag request =
                new CompoundTag();

        request.store(
                TAG_CHALLENGER_UUID,
                UUIDUtil.CODEC,
                challengerUuid
        );

        request.store(
                TAG_REQUEST_UUID,
                UUIDUtil.CODEC,
                requestUuid
        );

        request.putString(
                TAG_ARENA_ID,
                arenaId
        );

        requests.add(request);

        arenaTag.put(
                TAG_ARENA_REQUESTS,
                requests
        );

        ItemNbt.set(datapad, root);
    }

    public static boolean hasArenaRequests(
            ItemStack datapad
    ) {
        return !getArenaRequests(datapad).isEmpty();
    }

    public static List<ArenaRequestInfo> getArenaRequests(
            ItemStack datapad
    ) {
        List<ArenaRequestInfo> result =
                new ArrayList<>();

        CompoundTag root =
                ItemNbt.getOrNull(datapad);

        if (root == null
                || root.getCompound(TAG_ARENA).isEmpty()) {

            return result;
        }

        CompoundTag arenaTag =
                root.getCompoundOrEmpty(
                        TAG_ARENA
                );

        ListTag requests =
                arenaTag.getListOrEmpty(
                        TAG_ARENA_REQUESTS
                );

        for (int i = 0; i < requests.size(); i++) {

            CompoundTag request =
                    requests.getCompoundOrEmpty(i);

            result.add(
                    new ArenaRequestInfo(
                            request.read(
                                    TAG_REQUEST_UUID,
                                    UUIDUtil.CODEC
                            ).orElseThrow(),
                            request.read(
                                    TAG_CHALLENGER_UUID,
                                    UUIDUtil.CODEC
                            ).orElseThrow(),
                            request.getStringOr(
                                    TAG_ARENA_ID,
                                    ""
                            )
                    )
            );
        }

        return result;
    }

    public static void removeArenaRequest(
            ItemStack datapad,
            UUID requestUuid
    ) {
        CompoundTag root =
                ItemNbt.get(datapad);

        CompoundTag arenaTag =
                getArenaTag(root);

        ListTag requests =
                arenaTag.getListOrEmpty(
                        TAG_ARENA_REQUESTS
                );

        for (int i = requests.size() - 1; i >= 0; i--) {
            CompoundTag request =
                    requests.getCompoundOrEmpty(i);
            if (requestUuid.equals(
                    request.read(
                            TAG_REQUEST_UUID,
                            UUIDUtil.CODEC
                    ).orElseThrow()
            )) {
                requests.remove(i);
            }
        }

        arenaTag.put(
                TAG_ARENA_REQUESTS,
                requests
        );

        ItemNbt.set(datapad, root);
    }

    public static void clearArenaRequests(
            ItemStack datapad
    ) {
        CompoundTag root =
                ItemNbt.getOrNull(datapad);

        if (root == null
                || !root.contains(
                TAG_ARENA
        )) {

            return;
        }

        root.getCompoundOrEmpty(
                TAG_ARENA
        ).remove(
                TAG_ARENA_REQUESTS
        );

        ItemNbt.set(datapad, root);
    }

    //=============================================================
    // Arena登録関連
    //=============================================================

    public static void addArenaRegistration(
            ItemStack datapad,
            String arenaId
    ) {
        CompoundTag root =
                ItemNbt.get(datapad);

        CompoundTag arenaTag =
                getArenaTag(root);

        ListTag list =
                arenaTag.getListOrEmpty(
                        TAG_REGISTERED_ARENAS
                );

        // 重複防止
        for (int i = 0; i < list.size(); i++) {
            if (arenaId.equals(
                    list.getStringOr(i, "")
            )) {
                return;
            }
        }

        list.add(
                StringTag.valueOf(
                        arenaId
                )
        );

        arenaTag.put(
                TAG_REGISTERED_ARENAS,
                list
        );

        ItemNbt.set(datapad, root);
    }

    public static void removeArenaRegistration(
            ItemStack datapad,
            String arenaId
    ) {
        CompoundTag root =
                ItemNbt.get(datapad);

        CompoundTag arenaTag =
                getArenaTag(root);

        ListTag list =
                arenaTag.getListOrEmpty(
                        TAG_REGISTERED_ARENAS
                );

        for (int i = list.size() - 1; i >= 0; i--) {

            if (arenaId.equals(
                    list.getStringOr(i, "")
            )) {

                list.remove(i);
            }
        }

        arenaTag.put(
                TAG_REGISTERED_ARENAS,
                list
        );

        ItemNbt.set(datapad, root);
    }

    public static boolean isArenaRegistered(
            ItemStack datapad,
            String arenaId
    ) {
        CompoundTag root =
                ItemNbt.getOrNull(datapad);

        if (root == null
                || root.getCompound(TAG_ARENA).isEmpty()) {

            return false;
        }

        ListTag list =
                root.getCompoundOrEmpty(
                        TAG_ARENA
                ).getListOrEmpty(
                        TAG_REGISTERED_ARENAS
                );

        for (int i = 0; i < list.size(); i++) {

            if (arenaId.equals(
                    list.getStringOr(i, "")
            )) {

                return true;
            }
        }

        return false;
    }

    public static List<String> getRegisteredArenaIds(
            ItemStack datapad
    ) {
        List<String> result =
                new ArrayList<>();

        CompoundTag root =
                ItemNbt.getOrNull(datapad);

        if (root == null
                || root.getCompound(TAG_ARENA).isEmpty()) {

            return result;
        }

        ListTag list =
                root.getCompoundOrEmpty(
                        TAG_ARENA
                ).getListOrEmpty(
                        TAG_REGISTERED_ARENAS
                );

        for (int i = 0; i < list.size(); i++) {

            result.add(
                    list.getStringOr(i, "")
            );
        }

        return result;
    }

    //=============================================================
    // Arenaの帰還Pos関連
    //=============================================================

    public record ReturnLocation(
            ResourceKey<Level> dimension,
            BlockPos pos
    ) {
    }

    public static void setReturnLocation(
            ItemStack datapad,
            ResourceKey<Level> dimension,
            BlockPos pos
    ) {
        CompoundTag root =
                ItemNbt.get(datapad);

        CompoundTag arenaTag =
                getArenaTag(root);

        CompoundTag returnTag =
                new CompoundTag();

        returnTag.putString(
                TAG_RETURN_DIMENSION,
                dimension.identifier().toString()
        );

        returnTag.putInt(
                TAG_RETURN_X,
                pos.getX()
        );

        returnTag.putInt(
                TAG_RETURN_Y,
                pos.getY()
        );

        returnTag.putInt(
                TAG_RETURN_Z,
                pos.getZ()
        );

        arenaTag.put(
                TAG_RETURN_LOCATION,
                returnTag
        );

        ItemNbt.set(datapad, root);
    }

    @Nullable
    public static ReturnLocation getReturnLocation(
            ItemStack datapad
    ) {
        CompoundTag root =
                ItemNbt.getOrNull(datapad);

        if (root == null
                || root.getCompound(TAG_ARENA).isEmpty()) {

            return null;
        }

        CompoundTag arenaTag =
                root.getCompoundOrEmpty(
                        TAG_ARENA
                );

        if (arenaTag.getCompound(
                TAG_RETURN_LOCATION
        ).isEmpty()) {

            return null;
        }

        CompoundTag returnTag =
                arenaTag.getCompoundOrEmpty(
                        TAG_RETURN_LOCATION
                );

        ResourceKey<Level> dimension =
                ResourceKey.create(
                        Registries.DIMENSION,
                        Identifier.parse(
                                returnTag.getStringOr(
                                        TAG_RETURN_DIMENSION,
                                        ""
                                )
                        )
                );

        return new ReturnLocation(
                dimension,
                new BlockPos(
                        returnTag.getIntOr(
                                TAG_RETURN_X,
                                0
                        ),
                        returnTag.getIntOr(
                                TAG_RETURN_Y,
                                0
                        ),
                        returnTag.getIntOr(
                                TAG_RETURN_Z,
                                0
                        )
                )
        );
    }

    public static void clearReturnLocation(
            ItemStack datapad
    ) {
        CompoundTag root =
                ItemNbt.getOrNull(datapad);

        if (root == null
                || !root.contains(
                TAG_ARENA
        )) {

            return;
        }

        root.getCompoundOrEmpty(
                TAG_ARENA
        ).remove(
                TAG_RETURN_LOCATION
        );

        ItemNbt.set(datapad, root);
    }

    public static boolean hasReturnLocation(
            ItemStack datapad
    ) {
        return getReturnLocation(
                datapad
        ) != null;
    }

    public static List<ItemStack> getPlayersDataPads(Player player) {
        List<ItemStack> res = new ArrayList<>();

        for (var ent: player.getInventory().getNonEquipmentItems()) {
            if (ent.getItem() instanceof PomkotsDatapadItem) {
                res.add(ent);
            }
        }

        return res;
    }
}
