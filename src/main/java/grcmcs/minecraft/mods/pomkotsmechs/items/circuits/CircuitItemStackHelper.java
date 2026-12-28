package grcmcs.minecraft.mods.pomkotsmechs.items.circuits;

import grcmcs.minecraft.mods.pomkotsmechs.items.circuits.core.*;
import grcmcs.minecraft.mods.pomkotsmechs.items.circuits.core.data.CircuitSkillSnapshot;
import grcmcs.minecraft.mods.pomkotsmechs.items.circuits.core.generator.CircuitGenerator;
import grcmcs.minecraft.mods.pomkotsmechs.items.circuits.core.registry.CircuitRegistries;
import grcmcs.minecraft.mods.pomkotsmechs.port.ItemNbt;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public final class CircuitItemStackHelper {

    private static final String TAG_CIRCUIT = "Circuit";

    private static final String TAG_IDENTIFIED = "Identified";
    private static final String TAG_PREFIX = "Prefix";
    private static final String TAG_RARITY = "Rarity";
    private static final String TAG_SKILLS = "Skills";

    private CircuitItemStackHelper() {
    }

    public static boolean hasCircuitTag(ItemStack stack) {
        CompoundTag root = ItemNbt.view(stack);
        return root != null
                && root.getCompound(TAG_CIRCUIT).isPresent();
    }

    public static boolean isIdentified(ItemStack stack) {
        CompoundTag circuitTag =
                getCircuitTag(stack, false);

        if (circuitTag == null) {
            return false;
        }

        return circuitTag.getBooleanOr(TAG_IDENTIFIED, false)
                && circuitTag.getList(TAG_SKILLS).isPresent();
    }

    public static void setUnidentified(
            ItemStack stack,
            CircuitPrefix prefix,
            CircuitRarity rarity
    ) {
        editCircuitTag(stack, circuitTag -> {
            circuitTag.putBoolean(TAG_IDENTIFIED, false);
            circuitTag.putString(TAG_PREFIX, prefix.id().toString());
            circuitTag.putString(TAG_RARITY, rarity.serializedName());
            circuitTag.remove(TAG_SKILLS);
        });
    }

    public static void setIdentified(
            ItemStack stack,
            CircuitInstance instance
    ) {
        editCircuitTag(stack, circuitTag -> {
            circuitTag.putBoolean(TAG_IDENTIFIED, true);
            circuitTag.putString(TAG_PREFIX, instance.prefix().id().toString());
            circuitTag.putString(TAG_RARITY, instance.rarity().serializedName());

            ListTag skillsTag =
                    new ListTag();

            for (CircuitModifier modifier : instance.modifiers()) {
                CircuitSkillSnapshot snapshot =
                        CircuitSkillSnapshot.fromSkill(
                                modifier.skill()
                        );

                skillsTag.add(snapshot.save());
            }

            circuitTag.put(TAG_SKILLS, skillsTag);
        });
    }

    /**
     * 未鑑定なら、Prefix + Rarity からSkillを生成し、
     * Tooltip用Snapshot込みでNBTへ焼き込む。
     *
     * サーバー側から呼ぶ想定。
     */
    public static void ensureGenerated(
            ItemStack stack,
            RandomSource random
    ) {
        if (isIdentified(stack)) {
            return;
        }

        CompoundTag circuitTag =
                getCircuitTag(stack, true);

        CircuitPrefix prefix =
                readPrefix(circuitTag);

        CircuitRarity rarity =
                readRarity(circuitTag);

        CircuitInstance generated =
                CircuitGenerator.generate(
                        random,
                        prefix,
                        rarity
                );

        setIdentified(
                stack,
                generated
        );
    }

    /**
     * 能力計算用。
     *
     * サーバー側ではSkill IDからRegistryを引く。
     * クライアント側やRegistry未同期環境ではnull/空になる可能性があるので、
     * Tooltipには使わない。
     */
    public static CircuitInstance getCircuit(ItemStack stack) {
        if (!isIdentified(stack)) {
            return null;
        }

        CompoundTag circuitTag =
                getCircuitTag(stack, false);

        if (circuitTag == null) {
            return null;
        }

        CircuitPrefix prefix =
                readPrefix(circuitTag);

        CircuitRarity rarity =
                readRarity(circuitTag);

        List<CircuitModifier> modifiers =
                new ArrayList<>();

        ListTag skillsTag =
                circuitTag.getListOrEmpty(TAG_SKILLS);

        for (int i = 0; i < skillsTag.size(); i++) {
            CompoundTag skillTag =
                    skillsTag.getCompoundOrEmpty(i);

            Identifier skillId =
                    Identifier.tryParse(
                            skillTag.getStringOr("Id", "")
                    );

            if (skillId == null) {
                continue;
            }

            CircuitSkill skill =
                    CircuitRegistries.SKILLS.get(skillId);

            if (skill == null) {
                continue;
            }

            modifiers.add(
                    new CircuitModifier(skill)
            );
        }

        return new CircuitInstance(
                prefix,
                rarity,
                List.copyOf(modifiers)
        );
    }

    /**
     * Tooltip用。
     *
     * Registryを見ず、NBTに焼き込まれたSnapshotだけ読む。
     */
    public static List<CircuitSkillSnapshot> getSkillSnapshots(
            ItemStack stack
    ) {
        if (!isIdentified(stack)) {
            return List.of();
        }

        CompoundTag circuitTag =
                getCircuitTag(stack, false);

        if (circuitTag == null) {
            return List.of();
        }

        ListTag skillsTag =
                circuitTag.getListOrEmpty(TAG_SKILLS);

        List<CircuitSkillSnapshot> snapshots =
                new ArrayList<>();

        for (int i = 0; i < skillsTag.size(); i++) {
            CircuitSkillSnapshot snapshot =
                    CircuitSkillSnapshot.load(
                            skillsTag.getCompoundOrEmpty(i)
                    );

            if (snapshot != null) {
                snapshots.add(snapshot);
            }
        }

        return List.copyOf(snapshots);
    }

    public static CircuitPrefix getPrefixOrDefault(
            ItemStack stack
    ) {
        CompoundTag circuitTag =
                getCircuitTag(stack, false);

        if (circuitTag == null) {
            return CircuitPrefix.BALANCED;
        }

        return readPrefix(circuitTag);
    }

    public static CircuitRarity getRarityOrDefault(
            ItemStack stack
    ) {
        CompoundTag circuitTag =
                getCircuitTag(stack, false);

        if (circuitTag == null) {
            return CircuitRarity.COMMON;
        }

        return readRarity(circuitTag);
    }

    private static CompoundTag getCircuitTag(
            ItemStack stack,
            boolean create
    ) {
        // PORT-NOTE(26.3): item NBT is a copy now (custom_data); writers go through editCircuitTag.
        // Without create the result is the live tag (isIdentified runs per stack per tick): read only.
        if (!create) {
            CompoundTag root =
                    ItemNbt.view(stack);

            if (root == null) {
                return null;
            }

            if (root.getCompound(TAG_CIRCUIT).isEmpty()) {
                return null;
            }

            return root.getCompoundOrEmpty(TAG_CIRCUIT);
        }

        CompoundTag root =
                ItemNbt.get(stack);

        return root.getCompoundOrEmpty(TAG_CIRCUIT);
    }

    private static void editCircuitTag(
            ItemStack stack,
            Consumer<CompoundTag> editor
    ) {
        ItemNbt.edit(stack, root -> {
            CompoundTag circuitTag =
                    root.getCompoundOrEmpty(TAG_CIRCUIT);

            editor.accept(circuitTag);
            root.put(TAG_CIRCUIT, circuitTag);
        });
    }

    private static CircuitPrefix readPrefix(
            CompoundTag circuitTag
    ) {
        if (circuitTag.getString(TAG_PREFIX).isPresent()) {
            Identifier id =
                    Identifier.tryParse(
                            circuitTag.getStringOr(TAG_PREFIX, "")
                    );

            if (id != null) {
                CircuitPrefix prefix =
                        CircuitRegistries.PREFIXES.get(id);

                if (prefix != null) {
                    return prefix;
                }
            }
        }

        return CircuitPrefix.BALANCED;
    }

    private static CircuitRarity readRarity(
            CompoundTag circuitTag
    ) {
        if (circuitTag.getString(TAG_RARITY).isPresent()) {
            return CircuitRarity.byName(
                    circuitTag.getStringOr(TAG_RARITY, ""),
                    CircuitRarity.COMMON
            );
        }

        return CircuitRarity.COMMON;
    }
}
