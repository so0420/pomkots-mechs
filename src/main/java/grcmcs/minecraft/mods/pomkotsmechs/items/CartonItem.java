package grcmcs.minecraft.mods.pomkotsmechs.items;

import grcmcs.minecraft.mods.pomkotsmechs.client.renderer.CartonItemRenderer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.SingletonGeoAnimatable;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.renderer.GeoItemRenderer;
import com.geckolib.util.GeckoLibUtil;

import java.util.function.Consumer;

public class CartonItem extends Item implements GeoItem {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public CartonItem(Properties properties) {
        super(properties);
//        SingletonGeoAnimatable.registerSyncedAnimatable(this);
    }
//
//    @Override
//    public InteractionResult use(Level level, Player player, InteractionHand interactionHand) {
//        if (!level.isClientSide())
//            triggerAnim(player, GeoItem.getOrAssignId(player.getItemInHand(interactionHand), (ServerLevel) level), "Activation", "use");
//
//        player.startUsingItem(interactionHand);
//
//        return super.use(level, player, interactionHand);
//    }
//
//    @Override
//    public int getUseDuration(ItemStack stack) {
//        // 例えば 72000 (バニラの弓と同じ、事実上「無限に押せる」)
//        return 72000;
//    }
//
//    @Override
//    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remainingUseDuration) {
//        if (!level.isClientSide()) {
//        }
//    }
//
//    @Override
//    public void releaseUsing(ItemStack itemStack, Level level, LivingEntity livingEntity, int i) {
//        if (!level.isClientSide())
//            triggerAnim(livingEntity, GeoItem.getOrAssignId(itemStack, (ServerLevel) level), "Activation", "stop");
//
//        super.releaseUsing(itemStack, level, livingEntity, i);
//    }

    // PORT-NOTE(26.3): GeckoLib 5 wiring; the Architectury/Forge render-provider hooks (makeRenderer, regForForge) are gone.
    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        consumer.accept(new GeoRenderProvider() {
            private GeoItemRenderer<?> renderer;

            @Override
            public GeoItemRenderer<?> getGeoItemRenderer() {
                if (this.renderer == null)
                    this.renderer = (GeoItemRenderer<?>)newRenderer();

                return this.renderer;
            }
        });
    }

    public Object newRenderer() {
        return new CartonItemRenderer();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("Activation", 0, state -> PlayState.STOP)
                .triggerableAnim("use", RawAnimation.begin().thenPlayAndHold("animation.carton.use"))
                .triggerableAnim("stop", RawAnimation.begin().thenPlay("animation.carton.stopUsing"))
        );

        controllers.add(new AnimationController<>("base_controller", 0, state -> {
                    return state.setAndContinue(RawAnimation.begin().thenPlayAndHold("animation.carton.use"));

//            if (entity instanceof Player p) {
//
//                System.out.println(p + ":" +p.isShiftKeyDown());
//
//                if (p.isShiftKeyDown()) {
//                    state.getController().forceAnimationReset();
//                    return state.setAndContinue(RawAnimation.begin().thenPlayAndHold("animation.carton.use"));
//
//                } else {
//                    return state.setAndContinue(RawAnimation.begin().thenPlayAndHold("animation.carton.idle"));
//                }
//            } else {
//                System.out.println("hoge");
//                return PlayState.STOP;
//            }
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
