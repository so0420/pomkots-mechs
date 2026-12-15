package grcmcs.minecraft.mods.pomkotsmechs.entity.projectile;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.attributes.Attributes;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;

public class PlayerDummyEntity extends PathfinderMob implements GeoEntity, GeoAnimatable {
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    public static final float DEFAULT_SCALE = 1.0f;
    public static final Logger LOGGER = LoggerFactory.getLogger(PomkotsMechs.MODID);

    public PlayerDummyEntity(EntityType<? extends PathfinderMob> entityType, Level world) {
        super(entityType, world);

        this.getAttribute(Attributes.STEP_HEIGHT).setBaseValue(1.0F);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource s, float d) {
       if (s.getMsgId().equals("inWall")) {
           return false;
       }
       return super.hurtServer(level, s, d);
    }

    @Override
    public boolean causeFallDamage(double f1, float f2, DamageSource damageSource) {
        return false;
    }

    @Override
    public void tick() {
        if (this.getVehicle() == null) {
            if (this.level() instanceof ServerLevel serverLevel) {
                this.kill(serverLevel);
            }
        }
        super.tick();
    }

    @Override
    public void travel(Vec3 pos) {
        super.travel(pos);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("rotation", 0, event -> {
            return event.setAndContinue(RawAnimation.begin().thenPlayAndHold("animation.ossan.sit"));
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
