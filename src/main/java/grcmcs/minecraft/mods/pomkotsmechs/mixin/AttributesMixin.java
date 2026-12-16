package grcmcs.minecraft.mods.pomkotsmechs.mixin;

import net.minecraft.world.entity.ai.attributes.Attributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Slice;

@Mixin(Attributes.class)
public abstract class AttributesMixin {

    private static final double MAX_HEALTH_LIMIT = 100_000.0D;

    /**
     * Attributes.MAX_HEALTH の RangedAttribute 生成時に、
     * コンストラクター第4引数の最大値を差し替える。
     *
     * RangedAttribute(String descriptionId,
     *                 double defaultValue,
     *                 double minValue,
     *                 double maxValue)
     */
    // FIX(26.3): Attributes are declared alphabetically in 26.3, so ordinal 0 is now air_drag_modifier.
    // Slice from the "attribute.name.max_health" description id so the first ctor call after it is MAX_HEALTH's.
    @ModifyArg(
            method = "<clinit>",
            slice = @Slice(from = @At(value = "CONSTANT", args = "stringValue=attribute.name.max_health")),
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/ai/attributes/RangedAttribute;<init>(Ljava/lang/String;DDD)V",
                    ordinal = 0
            ),
            index = 3
    )
    private static double pomkotsmechs$increaseMaxHealthLimit(double original) {
        return MAX_HEALTH_LIMIT;
    }
}
