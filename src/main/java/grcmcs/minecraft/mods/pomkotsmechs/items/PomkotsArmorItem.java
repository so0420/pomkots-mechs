package grcmcs.minecraft.mods.pomkotsmechs.items;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.PomkotsArmorItemRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.BasePartsItem;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.ItemStack;
import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.object.PlayState;
import com.geckolib.renderer.GeoArmorRenderer;
import com.geckolib.util.GeckoLibUtil;

import java.util.function.Consumer;

public class PomkotsArmorItem extends Item implements GeoItem {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    // PORT-NOTE(26.3): ArmorItem is gone; the armor stats, equippable slot and equipment asset (ArmorMaterial's
    // asset id, minecraft:netherite for ArmorMaterials.NETHERITE) now come from Item.Properties.humanoidArmor.
    public PomkotsArmorItem(ArmorMaterial armorMaterial, ArmorType type, Properties properties) {
        super(properties.humanoidArmor(armorMaterial, type));
    }

    // Create our armor model/renderer and return it
    // PORT-NOTE(26.3): GeckoLib 5 wiring; the Architectury/Forge render-provider hooks (makeRenderer, regForForge) are gone.
    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        consumer.accept(new GeoRenderProvider() {
            private GeoArmorRenderer<?, ?> renderer;

            @Override
            public GeoArmorRenderer<?, ?> getGeoArmorRenderer(ItemStack itemStack, EquipmentSlot equipmentSlot) {
                if(this.renderer == null)
                    this.renderer = new PomkotsArmorItemRenderer();

                return this.renderer;
            }
        });
    }

    // Let's add our animation controller
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("base_controller", 20, state -> {
//            // Apply our generic idle animation.
//            // Whether it plays or not is decided down below.
//            state.getController().setAnimation(DefaultAnimations.IDLE);
//
//            // Let's gather some data from the state to use below
//            // This is the entity that is currently wearing/holding the item
//            Entity entity = state.getData(DataTickets.ENTITY);
//
//            // We'll just have ArmorStands always animate, so we can return here
//            if (entity instanceof ArmorStand)
//                return PlayState.CONTINUE;
//
//            // For this example, we only want the animation to play if the entity is wearing all pieces of the armor
//            // Let's collect the armor pieces the entity is currently wearing
//            Set<Item> wornArmor = new ObjectOpenHashSet<>();
//
//            for (ItemStack stack : entity.getArmorSlots()) {
//                // We can stop immediately if any of the slots are empty
//                if (stack.isEmpty())
//                    return PlayState.STOP;
//
//                wornArmor.add(stack.getItem());
//            }
//
//            // Check each of the pieces match our set
//            boolean isFullSet = wornArmor.containsAll(ObjectArrayList.of(
//                    PomkotsMechs.POMKOTS_ARMOR_HELMET,
//                    PomkotsMechs.POMKOTS_ARMOR_CHESTPLATE,
//                    PomkotsMechs.POMKOTS_ARMOR_LEGGINGS,
//                    PomkotsMechs.POMKOTS_ARMOR_BOOTS));
//
//            // Play the animation if the full set is being worn, otherwise stop
//            return isFullSet ? PlayState.CONTINUE : PlayState.STOP;
            return PlayState.STOP;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
