package grcmcs.minecraft.mods.pomkotsmechs.items.circuits;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.port.ItemNbt;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperties;
import net.minecraft.client.renderer.item.properties.select.SelectItemModelProperty;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * PORT-NOTE(26.3): item properties (ItemPropertiesRegistry) no longer exist. The six float properties
 * pomkotsmechs:circuit_offence|defence|energy|mobility|utility|balanced (1.0 when the circuit prefix matched) are replaced by
 * one select property {@code pomkotsmechs:circuit_prefix} that returns the stored prefix id ("pomkotsmechs:offence", ...,
 * "" when none). The switch to item/circuits/circuit_<name> lives in assets/pomkotsmechs/items/circuits/circuit.json.
 */
public final class CircuitItemProperties {

    private static final String TAG_CIRCUIT = "Circuit";
    private static final String TAG_PREFIX = "Prefix";

    public static final Identifier CIRCUIT_PREFIX_PROPERTY =
            Identifier.fromNamespaceAndPath(PomkotsMechs.MODID, "circuit_prefix");

    private CircuitItemProperties() {
    }

    public static void register() {
        SelectItemModelProperties.ID_MAPPER.put(CIRCUIT_PREFIX_PROPERTY, CircuitPrefixProperty.TYPE);
    }

    public record CircuitPrefixProperty() implements SelectItemModelProperty<String> {
        public static final SelectItemModelProperty.Type<CircuitPrefixProperty, String> TYPE =
                SelectItemModelProperty.Type.create(MapCodec.unit(new CircuitPrefixProperty()), Codec.STRING);

        @Override
        public String get(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity owner, int seed, ItemDisplayContext displayContext) {
            return readPrefix(stack);
        }

        @Override
        public Codec<String> valueCodec() {
            return Codec.STRING;
        }

        @Override
        public SelectItemModelProperty.Type<CircuitPrefixProperty, String> type() {
            return TYPE;
        }
    }

    private static String readPrefix(ItemStack stack) {
        CompoundTag root = ItemNbt.getOrNull(stack);
        if (root == null) {
            return "";
        }

        CompoundTag circuitTag = root.getCompound(TAG_CIRCUIT).orElse(null);
        if (circuitTag == null) {
            return "";
        }

        return circuitTag.getString(TAG_PREFIX).orElse("");
    }
}
