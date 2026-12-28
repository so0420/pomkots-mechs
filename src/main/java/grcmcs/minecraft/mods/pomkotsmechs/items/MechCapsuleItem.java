package grcmcs.minecraft.mods.pomkotsmechs.items;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.MechCapsuleProjectileEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.Pmvc01Entity;
import grcmcs.minecraft.mods.pomkotsmechs.port.ItemNbt;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MechCapsuleItem extends Item {
    public MechCapsuleItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        Component base = super.getName(stack);


        CompoundTag root = ItemNbt.getOrNull(stack);

        if (root == null || !root.contains(PomkotsMechs.nbtName("MechPreset"))) {
            return base;
        }

        CompoundTag preset = root.getCompoundOrEmpty(PomkotsMechs.nbtName("MechPreset"));

        if (!preset.contains(PomkotsMechs.nbtName("ModelName"))) {
            return base;
        }

        String no = preset.getStringOr(PomkotsMechs.nbtName("ModelName"), "");

        if (no.startsWith("Pmb")) {
            return base.copy().append(" (Boss: " + no + ")");
        } else if (no.startsWith("Pms")) {
            return base.copy().append(" (Mob: " + no + ")");
        } else {
            return base.copy().append(" (Model: " + no + ")");
        }
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        if (!level.isClientSide()) {
            MechCapsuleProjectileEntity projectile = new MechCapsuleProjectileEntity(level, player);
            projectile.setItem(stack);
            projectile.shootFromRotation(
                    player,
                    player.getXRot(),
                    player.getYRot(),
                    0.0F,
                    1.5F,   // 初速
                    1.0F    // ブレ
            );
            level.addFreshEntity(projectile);
        }

        player.awardStat(Stats.ITEM_USED.get(this));
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }

        return InteractionResult.SUCCESS;
    }

    public static LivingEntity generateEntity(Level level, ItemStack deployItem) {
        CompoundTag root = ItemNbt.getOrNull(deployItem);

        if (root == null || !root.contains(PomkotsMechs.nbtName("MechPreset"))) {
            return null;
        }

        CompoundTag preset = root.getCompoundOrEmpty(PomkotsMechs.nbtName("MechPreset"));

        if (!preset.contains(PomkotsMechs.nbtName("EntityType"))) {
            return null;
        }

        String entityTypeId = preset.getStringOr(PomkotsMechs.nbtName("EntityType"), "");
        var entType = getEntityType(Identifier.parse(entityTypeId));
        var ent = entType.create(level, EntitySpawnReason.SPAWN_ITEM_USE);

        if (ent instanceof LivingEntity livingEntity) {
            if (livingEntity instanceof Pmvc01Entity mech) {
                applyPresetToCustomMech(preset, mech);
                return mech;
            } else {
                return livingEntity;
            }
        } else {
            return null;
        }
    }

    public static EntityType<?> getEntityType(Identifier id) {
        return BuiltInRegistries.ENTITY_TYPE.getValue(id);
    }

    public static void applyPresetToCustomMech(
            CompoundTag preset,
            Pmvc01Entity mech
    ) {
        if (preset.contains(PomkotsMechs.nbtName("Color"))) {
            mech.setTextureColor(preset.getIntOr(PomkotsMechs.nbtName("Color"), 0));
        }

        if (!preset.contains(PomkotsMechs.nbtName("Parts"))) return;

        ListTag parts = preset.getListOrEmpty(PomkotsMechs.nbtName("Parts"));
        for (Tag t : parts) {
            CompoundTag p = (CompoundTag) t;

            int slot = p.getIntOr(PomkotsMechs.nbtName("Slot"), 0);
            String itemId = p.getStringOr(PomkotsMechs.nbtName("Item"), "");

            ItemStack partStack = ItemStack.EMPTY;
            if (!PomkotsMechs.nbtName("empty").equals(itemId)) {
                Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(itemId));
                int count = p.getIntOr(PomkotsMechs.nbtName("Count"), 0);

                partStack = new ItemStack(item, count);

                if (p.contains(PomkotsMechs.nbtName("Tag"))) {
                    ItemNbt.set(partStack, p.getCompoundOrEmpty(PomkotsMechs.nbtName("Tag")).copy());
                }
            }

            mech.setItem(slot, partStack);
        }

        mech.setChanged();
        mech.setHealth(mech.getMaxHealth());
    }

    public static CompoundTag createPresetTag(
            String modelName,
            Identifier mechType,
            int color,
            List<PresetPart> parts
    ) {
        CompoundTag root = new CompoundTag();
        CompoundTag preset = new CompoundTag();

        preset.putString(PomkotsMechs.nbtName("ModelName"), modelName);
        preset.putString(PomkotsMechs.nbtName("EntityType"), mechType.toString());

        if (mechType.getPath().equals("pmvc01")) {
            preset.putInt(PomkotsMechs.nbtName("Color"), color);

            if (parts != null) {
                ListTag list = new ListTag();
                for (PresetPart p : parts) {
                    CompoundTag t = new CompoundTag();
                    t.putInt(PomkotsMechs.nbtName("Slot"), p.slot());
                    t.putString(PomkotsMechs.nbtName("Item"), p.item().toString());
                    t.putInt(PomkotsMechs.nbtName("Count"), p.count());
                    if (p.tag() != null) {
                        t.put(PomkotsMechs.nbtName("Tag"), p.tag());
                    }
                    list.add(t);
                }

                preset.put(PomkotsMechs.nbtName("Parts"), list);
            }
        }

        root.put(PomkotsMechs.nbtName("MechPreset"), preset);

        return root;
    }

    public record PresetPart(
            int slot,
            Identifier item,
            int count,
            CompoundTag tag
    ) {}

    private static CompoundTag levelTag(int lv) {
        CompoundTag t = new CompoundTag();
        t.putInt(PomkotsMechs.nbtName("Level"), lv);
        return t;
    }

    //"0gray", "1darkgray", "2white", "3red", "4green", "5lightgreen","6blue", "7orange", "rusty"
    public static void buildPreset(String presetName, ItemStack stack) {
        CompoundTag preset = null;

        if ("Rusty".equals(presetName)) {
            preset = createPresetTag(
                    presetName,
                    PomkotsMechs.id("pmvc01"),
                    8,
                    List.of(
                            new PresetPart(Pmvc01Entity.INV_PARTS_HEAD, PomkotsMechs.id("rustyhead"), 1, levelTag(2)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_BODY, PomkotsMechs.id("rustybody"), 1, levelTag(2)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_ARMS, PomkotsMechs.id("rustyarm"), 1, levelTag(2)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_LEGS, PomkotsMechs.id("rustylegs"), 1, levelTag(2)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_GENERATOR, PomkotsMechs.id("shiga"), 1, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_BOOSTER, PomkotsMechs.id("narita"), 1, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_RIGHT_HAND, PomkotsMechs.id("shakuji"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_LEFT_HAND, PomkotsMechs.id("tenpou"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_RIGHT_SHOULDER, PomkotsMechs.id("kawasemi"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_LEFT_SHOULDER, PomkotsMechs.id("kawasemi"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_EXT1, PomkotsMechs.id("protosbunit"), 1, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_EXT2, PomkotsMechs.id("circuitsoftlock"), 1, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_AMMO_RA, PomkotsMechs.id("magazinerifle"), 32, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_AMMO_LA, PomkotsMechs.id("empty"), 32, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_AMMO_RS, PomkotsMechs.id("magazinemissile"), 12, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_AMMO_LS, PomkotsMechs.id("magazinemissile"), 12, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_FUEL, PomkotsMechs.id("pellet"), 64, levelTag(1))
                    )
            );
        } else if ("Deneb".equals(presetName)) {
            preset = createPresetTag(
                    presetName,
                    PomkotsMechs.id("pmvc01"),
                    6,
                    List.of(
                            new PresetPart(Pmvc01Entity.INV_PARTS_HEAD, PomkotsMechs.id("denebhead"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_BODY, PomkotsMechs.id("denebbody"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_ARMS, PomkotsMechs.id("denebarm"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_LEGS, PomkotsMechs.id("deneblegs"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_GENERATOR, PomkotsMechs.id("saga"), 1, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_BOOSTER, PomkotsMechs.id("kansai"), 1, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_RIGHT_HAND, PomkotsMechs.id("shinobazu"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_LEFT_HAND, PomkotsMechs.id("senzoku"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_RIGHT_SHOULDER, PomkotsMechs.id("tsubame"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_LEFT_SHOULDER, PomkotsMechs.id("tsubame"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_EXT1, PomkotsMechs.id("protosbunit"), 1, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_EXT2, PomkotsMechs.id("circuitsoftlock"), 1, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_AMMO_RA, PomkotsMechs.id("magazinemachinegun"), 32, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_AMMO_LA, PomkotsMechs.id("magazineshotgun"), 32, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_AMMO_RS, PomkotsMechs.id("magazinemissile"), 12, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_AMMO_LS, PomkotsMechs.id("magazinemissile"), 12, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_FUEL, PomkotsMechs.id("pellet"), 64, levelTag(1))
                    )
            );
        } else if ("Altair".equals(presetName)) {
            preset = createPresetTag(
                    presetName,
                    PomkotsMechs.id("pmvc01"),
                    3,
                    List.of(
                            new PresetPart(Pmvc01Entity.INV_PARTS_HEAD, PomkotsMechs.id("altairhead"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_BODY, PomkotsMechs.id("altairbody"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_ARMS, PomkotsMechs.id("altairarm"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_LEGS, PomkotsMechs.id("altairlegs"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_GENERATOR, PomkotsMechs.id("saga"), 1, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_BOOSTER, PomkotsMechs.id("kansai"), 1, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_RIGHT_HAND, PomkotsMechs.id("shinobazu"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_LEFT_HAND, PomkotsMechs.id("tenpou"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_RIGHT_SHOULDER, PomkotsMechs.id("nosuri"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_LEFT_SHOULDER, PomkotsMechs.id("biwa"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_EXT1, PomkotsMechs.id("protosbunit"), 1, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_EXT2, PomkotsMechs.id("circuitsoftlock"), 1, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_AMMO_RA, PomkotsMechs.id("magazinemachinegun"), 32, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_AMMO_LA, PomkotsMechs.id("empty"), 32, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_AMMO_RS, PomkotsMechs.id("magazinemissile"), 12, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_AMMO_LS, PomkotsMechs.id("magazinegrenade"), 12, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_FUEL, PomkotsMechs.id("pellet"), 64, levelTag(1))
                    )
            );
        } else if ("Vega".equals(presetName)) {
            preset = createPresetTag(
                    presetName,
                    PomkotsMechs.id("pmvc01"),
                    7,
                    List.of(
                            new PresetPart(Pmvc01Entity.INV_PARTS_HEAD, PomkotsMechs.id("vegahead"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_BODY, PomkotsMechs.id("vegabody"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_ARMS, PomkotsMechs.id("vegaarm"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_LEGS, PomkotsMechs.id("vegalegs"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_GENERATOR, PomkotsMechs.id("shiga"), 1, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_BOOSTER, PomkotsMechs.id("narita"), 1, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_RIGHT_HAND, PomkotsMechs.id("kasumi"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_LEFT_HAND, PomkotsMechs.id("kasumi"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_RIGHT_SHOULDER, PomkotsMechs.id("biwa"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_LEFT_SHOULDER, PomkotsMechs.id("biwa"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_EXT1, PomkotsMechs.id("protosbunit"), 1, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_EXT2, PomkotsMechs.id("circuitsoftlock"), 1, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_AMMO_RA, PomkotsMechs.id("magazinegatling"), 32, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_AMMO_LA, PomkotsMechs.id("magazinegatling"), 32, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_AMMO_RS, PomkotsMechs.id("magazinegrenade"), 12, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_AMMO_LS, PomkotsMechs.id("magazinegrenade"), 12, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_FUEL, PomkotsMechs.id("pellet"), 64, levelTag(1))
                    )
            );
        } else if ("Sirius".equals(presetName)) {
            preset = createPresetTag(
                    presetName,
                    PomkotsMechs.id("pmvc01"),
                    2,
                    List.of(
                            new PresetPart(Pmvc01Entity.INV_PARTS_HEAD, PomkotsMechs.id("siriushead"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_BODY, PomkotsMechs.id("siriusbody"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_ARMS, PomkotsMechs.id("siriusarm"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_LEGS, PomkotsMechs.id("siriuslegs"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_GENERATOR, PomkotsMechs.id("saga"), 1, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_BOOSTER, PomkotsMechs.id("kansai"), 1, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_RIGHT_HAND, PomkotsMechs.id("shakuji"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_LEFT_HAND, PomkotsMechs.id("shakuji"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_RIGHT_SHOULDER, PomkotsMechs.id("empty"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_LEFT_SHOULDER, PomkotsMechs.id("kawasemi"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_EXT1, PomkotsMechs.id("protosbunit"), 1, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_EXT2, PomkotsMechs.id("circuitsoftlock"), 1, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_AMMO_RA, PomkotsMechs.id("magazinerifle"), 32, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_AMMO_LA, PomkotsMechs.id("magazinerifle"), 32, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_AMMO_RS, PomkotsMechs.id("empty"), 12, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_AMMO_LS, PomkotsMechs.id("magazinemissile"), 12, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_FUEL, PomkotsMechs.id("pellet"), 64, levelTag(1))
                    )
            );
        } else if ("Aldebaran".equals(presetName)) {
            preset = createPresetTag(
                    presetName,
                    PomkotsMechs.id("pmvc01"),
                    4,
                    List.of(
                            new PresetPart(Pmvc01Entity.INV_PARTS_HEAD, PomkotsMechs.id("aldebaranhead"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_BODY, PomkotsMechs.id("aldebaranbody"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_ARMS, PomkotsMechs.id("aldebaranarm"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_LEGS, PomkotsMechs.id("aldebaranlegs"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_GENERATOR, PomkotsMechs.id("chiba"), 1, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_BOOSTER, PomkotsMechs.id("haneda"), 1, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_RIGHT_HAND, PomkotsMechs.id("kasumi"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_LEFT_HAND, PomkotsMechs.id("kasumi"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_RIGHT_SHOULDER, PomkotsMechs.id("suwa"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_LEFT_SHOULDER, PomkotsMechs.id("suwa"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_EXT1, PomkotsMechs.id("protosbunit"), 1, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_EXT2, PomkotsMechs.id("circuitsoftlock"), 1, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_AMMO_RA, PomkotsMechs.id("magazinegatling"), 32, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_AMMO_LA, PomkotsMechs.id("magazinegatling"), 32, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_AMMO_RS, PomkotsMechs.id("magazinegatling"), 32, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_AMMO_LS, PomkotsMechs.id("magazinegatling"), 32, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_FUEL, PomkotsMechs.id("pellet"), 64, levelTag(1))
                    )
            );
        } else if ("Muknvali".equals(presetName)) {
            preset = createPresetTag(
                    presetName,
                    PomkotsMechs.id("pmvc01"),
                    1,
                    List.of(
                            new PresetPart(Pmvc01Entity.INV_PARTS_HEAD, PomkotsMechs.id("muknvalihead"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_BODY, PomkotsMechs.id("muknvalibody"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_ARMS, PomkotsMechs.id("muknvaliarm"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_LEGS, PomkotsMechs.id("muknvalilegs"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_GENERATOR, PomkotsMechs.id("chiba"), 1, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_BOOSTER, PomkotsMechs.id("haneda"), 1, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_RIGHT_HAND, PomkotsMechs.id("kasumi"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_LEFT_HAND, PomkotsMechs.id("kagenobu"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_RIGHT_SHOULDER, PomkotsMechs.id("mukudori"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_LEFT_SHOULDER, PomkotsMechs.id("biwa"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_EXT1, PomkotsMechs.id("protosbunit"), 1, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_EXT2, PomkotsMechs.id("circuitsoftlock"), 1, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_AMMO_RA, PomkotsMechs.id("magazinegatling"), 32, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_AMMO_LA, PomkotsMechs.id("empty"), 32, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_AMMO_RS, PomkotsMechs.id("magazinemissile"), 12, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_AMMO_LS, PomkotsMechs.id("magazinegrenade"), 12, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_FUEL, PomkotsMechs.id("pellet"), 64, levelTag(1))
                    )
            );
        } else if ("Antares".equals(presetName)) {
            preset = createPresetTag(
                    presetName,
                    PomkotsMechs.id("pmvc01"),
                    3,
                    List.of(
                            new PresetPart(Pmvc01Entity.INV_PARTS_HEAD, PomkotsMechs.id("antareshead"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_BODY, PomkotsMechs.id("antaresbody"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_ARMS, PomkotsMechs.id("antaresarm"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_LEGS, PomkotsMechs.id("antareslegs"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_GENERATOR, PomkotsMechs.id("chiba"), 1, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_BOOSTER, PomkotsMechs.id("haneda"), 1, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_RIGHT_HAND, PomkotsMechs.id("kasumi"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_LEFT_HAND, PomkotsMechs.id("kasumi"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_RIGHT_SHOULDER, PomkotsMechs.id("biwa"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_LEFT_SHOULDER, PomkotsMechs.id("kawasemi"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_EXT1, PomkotsMechs.id("protosbunit"), 1, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_EXT2, PomkotsMechs.id("circuitsoftlock"), 1, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_AMMO_RA, PomkotsMechs.id("magazinegatling"), 32, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_AMMO_LA, PomkotsMechs.id("magazinegatling"), 32, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_AMMO_RS, PomkotsMechs.id("magazinegrenade"), 12, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_AMMO_LS, PomkotsMechs.id("magazinemissile"), 12, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_FUEL, PomkotsMechs.id("pellet"), 64, levelTag(1))
                    )
            );
        } else if ("Rigel".equals(presetName)) {
            preset = createPresetTag(
                    presetName,
                    PomkotsMechs.id("pmvc01"),
                    4,
                    List.of(
                            new PresetPart(Pmvc01Entity.INV_PARTS_HEAD, PomkotsMechs.id("rigelhead"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_BODY, PomkotsMechs.id("rigelbody"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_ARMS, PomkotsMechs.id("rigelarm"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_LEGS, PomkotsMechs.id("rigellegs"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_GENERATOR, PomkotsMechs.id("chiba"), 1, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_PARTS_BOOSTER, PomkotsMechs.id("haneda"), 1, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_RIGHT_HAND, PomkotsMechs.id("kagami"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_LEFT_HAND, PomkotsMechs.id("kasumi"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_RIGHT_SHOULDER, PomkotsMechs.id("biwa"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_LEFT_SHOULDER, PomkotsMechs.id("mukudori"), 1, levelTag(5)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_EXT1, PomkotsMechs.id("protosbunit"), 1, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_WEAPON_EXT2, PomkotsMechs.id("circuitsoftlock"), 1, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_AMMO_RA, PomkotsMechs.id("magazinegrenade"), 12, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_AMMO_LA, PomkotsMechs.id("magazinegatling"), 32, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_AMMO_RS, PomkotsMechs.id("magazinegrenade"), 12, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_AMMO_LS, PomkotsMechs.id("magazinemissile"), 12, levelTag(1)),
                            new PresetPart(Pmvc01Entity.INV_FUEL, PomkotsMechs.id("pellet"), 64, levelTag(1))
                    )
            );
        } else if (presetName.startsWith("Mech PMB")) {
            preset = createBossMechPreset(presetName);
        } else if ("Pmb01Mk2".equals(presetName)){
            preset = createPresetTag(
                    presetName,
                    PomkotsMechs.id("pmb01mk2"),
                    0,
                    null
            );
        } else if ("Pmb02".equals(presetName)){
            preset = createPresetTag(
                    presetName,
                    PomkotsMechs.id("pmb02"),
                    0,
                    null
            );
        } else if ("Pmb03".equals(presetName)){
            preset = createPresetTag(
                    presetName,
                    PomkotsMechs.id("pmb03"),
                    0,
                    null
            );
        } else if ("Pmb04".equals(presetName)){
            preset = createPresetTag(
                    presetName,
                    PomkotsMechs.id("pmb04"),
                    0,
                    null
            );
        } else if ("Pmb05".equals(presetName)){
            preset = createPresetTag(
                    presetName,
                    PomkotsMechs.id("pmb05"),
                    0,
                    null
            );
        } else if ("Pmb06".equals(presetName)){
            preset = createPresetTag(
                    presetName,
                    PomkotsMechs.id("pmb06"),
                    0,
                    null
            );
        } else if ("Pmb07".equals(presetName)){
            preset = createPresetTag(
                    presetName,
                    PomkotsMechs.id("pmb07"),
                    0,
                    null
            );
        } else if ("Pmb08".equals(presetName)){
            preset = createPresetTag(
                    presetName,
                    PomkotsMechs.id("pmb08"),
                    0,
                    null
            );
        } else if ("Pmb09".equals(presetName)){
            preset = createPresetTag(
                    presetName,
                    PomkotsMechs.id("pmb09"),
                    0,
                    null
            );
        } else if ("Pmb10".equals(presetName)){
            preset = createPresetTag(
                    presetName,
                    PomkotsMechs.id("pmb10"),
                    0,
                    null
            );
        } else if ("Pmb11".equals(presetName)){
            preset = createPresetTag(
                    presetName,
                    PomkotsMechs.id("pmb11"),
                    0,
                    null
            );
        } else if ("Pmb12".equals(presetName)){
            preset = createPresetTag(
                    presetName,
                    PomkotsMechs.id("pmb12"),
                    0,
                    null
            );
        } else if ("Pmb12Mk2".equals(presetName)){
            preset = createPresetTag(
                    presetName,
                    PomkotsMechs.id("pmb12mk2"),
                    0,
                    null
            );
        } else if ("Pmb13".equals(presetName)){
            preset = createPresetTag(
                    presetName,
                    PomkotsMechs.id("pmb13"),
                    0,
                    null
            );
        } else if ("Pmb99".equals(presetName)){
            preset = createPresetTag(
                    presetName,
                    PomkotsMechs.id("pmb99"),
                    0,
                    null
            );
        } else if ("Pms01".equals(presetName)){
            preset = createPresetTag(
                    presetName,
                    PomkotsMechs.id("pms01"),
                    0,
                    null
            );
        } else if ("Pms02".equals(presetName)){
            preset = createPresetTag(
                    presetName,
                    PomkotsMechs.id("pms02"),
                    0,
                    null
            );
        } else if ("Pms03".equals(presetName)){
            preset = createPresetTag(
                    presetName,
                    PomkotsMechs.id("pms03"),
                    0,
                    null
            );
        } else if ("Pms04".equals(presetName)){
            preset = createPresetTag(
                    presetName,
                    PomkotsMechs.id("pms04"),
                    0,
                    null
            );
        } else if ("Pms05".equals(presetName)){
            preset = createPresetTag(
                    presetName,
                    PomkotsMechs.id("pms05"),
                    0,
                    null
            );
        } else if ("Pms06".equals(presetName)){
            preset = createPresetTag(
                    presetName,
                    PomkotsMechs.id("pms06"),
                    0,
                    null
            );
        } else if ("Pms07".equals(presetName)){
            preset = createPresetTag(
                    presetName,
                    PomkotsMechs.id("pms07"),
                    0,
                    null
            );
        } else if ("Pms08".equals(presetName)){
            preset = createPresetTag(
                    presetName,
                    PomkotsMechs.id("pms08"),
                    0,
                    null
            );
        } else if ("Pms09".equals(presetName)){
            preset = createPresetTag(
                    presetName,
                    PomkotsMechs.id("pms09"),
                    0,
                    null
            );
        } else if ("Pms10".equals(presetName)){
            preset = createPresetTag(
                    presetName,
                    PomkotsMechs.id("pms10"),
                    0,
                    null
            );
        }

        if (preset != null) {
            CompoundTag presetTag = preset;
            ItemNbt.edit(stack, root -> root.merge(presetTag));
        }
    }

    /** Rideable mech built from the parts of a boss, e.g. "Mech PMB09". */
    private static CompoundTag createBossMechPreset(String presetName) {
        String series = presetName.substring("Mech ".length()).toLowerCase(Locale.ROOT);
        // weapons in the order right hand, left hand, right shoulder, left shoulder, each with its magazine
        record Loadout(int color, List<String> weapons, List<String> magazines) {}
        Loadout loadout = switch (series) {
            case "pmb09" -> new Loadout(0, List.of("kasumi", "kasumi", "pmb09cannon", "pmb09cannon"),
                    List.of("magazinegatling", "magazinegatling", "magazinegrenade", "magazinegrenade"));
            case "pmb10" -> new Loadout(4, List.of("pmb10rifle", "tenpou", "pmb10missile", "pmb10missile"),
                    List.of("magazinerifle", "", "magazinemissile", "magazinemissile"));
            case "pmb11" -> new Loadout(8, List.of("shakuji", "shakuji", "pmb11wing", "pmb11wing"),
                    List.of("magazinerifle", "magazinerifle", "magazinemissile", "magazinemissile"));
            case "pmb12" -> new Loadout(1, List.of("tsurugi", "mashu", "kawasemi", "kawasemi"),
                    List.of("", "", "magazinemissile", "magazinemissile"));
            case "pmb12mk2" -> new Loadout(1, List.of("tsurugi", "mashu", "pmb12mk2tentacle", "pmb12mk2tentacle"),
                    List.of("", "", "", ""));
            case "pmb13" -> new Loadout(3, List.of("pmb13rifle", "pmb12blade", "kawasemi", "kawasemi"),
                    List.of("", "", "magazinemissile", "magazinemissile"));
            default -> null;
        };
        if (loadout == null) {
            return null;
        }

        List<PresetPart> parts = new ArrayList<>(List.of(
                new PresetPart(Pmvc01Entity.INV_PARTS_HEAD, PomkotsMechs.id(series + "head"), 1, levelTag(5)),
                new PresetPart(Pmvc01Entity.INV_PARTS_BODY, PomkotsMechs.id(series + "body"), 1, levelTag(5)),
                new PresetPart(Pmvc01Entity.INV_PARTS_ARMS, PomkotsMechs.id(series + "arm"), 1, levelTag(5)),
                new PresetPart(Pmvc01Entity.INV_PARTS_LEGS, PomkotsMechs.id(series + "legs"), 1, levelTag(5)),
                new PresetPart(Pmvc01Entity.INV_PARTS_GENERATOR, PomkotsMechs.id("chiba"), 1, levelTag(1)),
                new PresetPart(Pmvc01Entity.INV_PARTS_BOOSTER, PomkotsMechs.id("haneda"), 1, levelTag(1)),
                new PresetPart(Pmvc01Entity.INV_WEAPON_EXT1, PomkotsMechs.id(series.equals("pmb13") ? "flightunit" : "protosbunit"), 1, levelTag(1)),
                new PresetPart(Pmvc01Entity.INV_WEAPON_EXT2, PomkotsMechs.id("circuitsoftlock"), 1, levelTag(1)),
                new PresetPart(Pmvc01Entity.INV_FUEL, PomkotsMechs.id("pellet"), 64, levelTag(1))));
        int[] weaponSlots = {Pmvc01Entity.INV_WEAPON_RIGHT_HAND, Pmvc01Entity.INV_WEAPON_LEFT_HAND,
                Pmvc01Entity.INV_WEAPON_RIGHT_SHOULDER, Pmvc01Entity.INV_WEAPON_LEFT_SHOULDER};
        int[] ammoSlots = {Pmvc01Entity.INV_AMMO_RA, Pmvc01Entity.INV_AMMO_LA, Pmvc01Entity.INV_AMMO_RS, Pmvc01Entity.INV_AMMO_LS};
        for (int i = 0; i < weaponSlots.length; i++) {
            parts.add(new PresetPart(weaponSlots[i], PomkotsMechs.id(loadout.weapons().get(i)), 1, levelTag(5)));
            String magazine = loadout.magazines().get(i);
            if (!magazine.isEmpty()) {
                parts.add(new PresetPart(ammoSlots[i], PomkotsMechs.id(magazine), magazine.equals("magazinegatling") ? 32 : 12, levelTag(1)));
            }
        }
        return createPresetTag(presetName, PomkotsMechs.id("pmvc01"), loadout.color(), parts);
    }
}
