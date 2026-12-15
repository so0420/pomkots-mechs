package grcmcs.minecraft.mods.pomkotsmechs.client.misc;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.items.MechCapsule2Item;
import grcmcs.minecraft.mods.pomkotsmechs.items.circuits.CircuitItemStackHelper;
import grcmcs.minecraft.mods.pomkotsmechs.port.ItemNbt;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.color.item.ItemTintSources;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * PORT-NOTE(26.3): replaces the three ColorHandlerRegistry.registerItemColors lambdas of PomkotsMechsClient.
 * Item colours are now tint sources referenced from the item model definitions (assets/pomkotsmechs/items/*.json);
 * the old tintIndex is the "layer" field (or the position in the "tints" list). 1.20.1 ignored the alpha of item
 * colours, 26.3 multiplies ARGB, so RGB values are made opaque.
 */
public final class PomkotsItemTintSources {
    private PomkotsItemTintSources() {
    }

    public static void register() {
        ItemTintSources.ID_MAPPER.put(PomkotsMechs.id("mech_capsule"), MechCapsuleTint.MAP_CODEC);
        ItemTintSources.ID_MAPPER.put(PomkotsMechs.id("mech_capsule2"), MechCapsule2Tint.MAP_CODEC);
        ItemTintSources.ID_MAPPER.put(PomkotsMechs.id("circuit_rarity"), CircuitRarityTint.MAP_CODEC);
    }

    /** pomkotsmechs:mech_capsule {"layer": 0|1}: custom data PrimaryColor (layer 0) / SecondaryColor (layer 1). */
    public record MechCapsuleTint(int layer) implements ItemTintSource {
        public static final MapCodec<MechCapsuleTint> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.INT.optionalFieldOf("layer", 0).forGetter(MechCapsuleTint::layer)
        ).apply(i, MechCapsuleTint::new));

        @Override
        public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
            CompoundTag tag = ItemNbt.getOrNull(stack);
            if (tag == null) return 0xFFFFFFFF;

            if (layer == 0 && tag.contains(PomkotsMechs.nbtName("PrimaryColor"))) return ARGB.opaque(tag.getIntOr(PomkotsMechs.nbtName("PrimaryColor"), 0));
            if (layer == 1 && tag.contains(PomkotsMechs.nbtName("SecondaryColor"))) return ARGB.opaque(tag.getIntOr(PomkotsMechs.nbtName("SecondaryColor"), 0));

            return 0xFFFFFFFF;
        }

        @Override
        public MapCodec<MechCapsuleTint> type() {
            return MAP_CODEC;
        }
    }

    /** pomkotsmechs:mech_capsule2 {"layer": 0|1}: grey body, green lamp while a mech is stored. */
    public record MechCapsule2Tint(int layer) implements ItemTintSource {
        public static final MapCodec<MechCapsule2Tint> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.INT.optionalFieldOf("layer", 0).forGetter(MechCapsule2Tint::layer)
        ).apply(i, MechCapsule2Tint::new));

        @Override
        public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
            if (!(stack.getItem() instanceof MechCapsule2Item)) {
                return 0xFFFFFFFF;
            }

            if (layer == 0) {
                return 0xFFADADAD;

            } else if (layer == 1) {
                if (MechCapsule2Item.hasStoredMech(stack)) {
                    return 0xFF7DFF70;
                } else {
                    return 0xFFFFFFFF;
                }
            }

            return 0xFFFFFFFF;
        }

        @Override
        public MapCodec<MechCapsule2Tint> type() {
            return MAP_CODEC;
        }
    }

    /** pomkotsmechs:circuit_rarity: rarity colour of the circuit (old tintIndex 0). */
    public record CircuitRarityTint() implements ItemTintSource {
        public static final MapCodec<CircuitRarityTint> MAP_CODEC = MapCodec.unit(new CircuitRarityTint());

        @Override
        public int calculate(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
            return ARGB.opaque(CircuitItemStackHelper.getRarityOrDefault(stack).tintColor());
        }

        @Override
        public MapCodec<CircuitRarityTint> type() {
            return MAP_CODEC;
        }
    }
}
