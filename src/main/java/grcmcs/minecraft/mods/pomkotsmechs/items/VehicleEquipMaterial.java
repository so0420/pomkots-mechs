package grcmcs.minecraft.mods.pomkotsmechs.items;


import net.minecraft.world.item.crafting.Ingredient;

// PORT-NOTE(26.3): the Tier interface is gone (tool tiers are the ToolMaterial record now). This class was not
// referenced anywhere, so it keeps its values without implementing a vanilla interface.
public class VehicleEquipMaterial {
    public static final VehicleEquipMaterial INSTANCE = new VehicleEquipMaterial();

    public int getUses() {
        return 0;
    }

    public float getSpeed() {
        return 0;
    }

    public float getAttackDamageBonus() {
        return 0;
    }

    public int getLevel() {
        return 0;
    }

    public int getEnchantmentValue() {
        return 0;
    }

    public Ingredient getRepairIngredient() {
        return null;
    }
}
