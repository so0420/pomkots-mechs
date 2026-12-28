package grcmcs.minecraft.mods.pomkotsmechs.entity.monster.mob.tiny;

import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.MonsterAnimations;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.GenericPomkotsMonster;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.mob.tiny.goal.MeleeAttackGoal2;
import grcmcs.minecraft.mods.pomkotsmechs.util.Utils;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.state.KeyFrameEvent;
import com.geckolib.cache.animation.keyframeevent.SoundKeyframeData;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;

public class Pmss01Entity extends BaseTinyMonsterEntity implements GeoEntity, GeoAnimatable {

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    public static final float DEFAULT_SCALE = 1.0f;

    private static final Vec3 ATTACK_OFFSET = new Vec3(0, 0, 2);
    private static final double ATTACK_RADIUS = 2.5F;

    @Override
    public String getMechName() {
        return "pmss01";
    }

    public Pmss01Entity(EntityType<? extends GenericPomkotsMonster> entityType, Level world) {
        super(entityType, world);
    }

    @Override
    public void tick() {
        super.tick();
        if (isAttacking()) {
            this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
        }
    }

    @Override
    protected void startAttack() {
        super.startAttack();
        this.triggerAnim("shoot_controller", "attack_melee");
    }

    @Override
    protected void tickAttack() {
        super.tickAttack();

        if (this.attackingTime == 10) {
            actualAttack();
        }
    }

    private void actualAttack() {
        var impactPoint = Utils.computeAoeCenter(this, ATTACK_OFFSET);
        Utils.doCircleAoeDamageAndKnockback(
                this.level(),
                this,
                impactPoint,
                ATTACK_RADIUS,
                getMechData().meleeDamage,
                2,
                0.5
        );
    }

    @Override
    public int getMaxAttackCooltime() {
        return 60;
    }

    @Override
    public int getMaxAttackTicks() {
        return 20;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.addGoal(1, new MeleeAttackGoal2(this, getMechData().speed, false));
        this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, getMechData().speed));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("basic_move", 0, event -> {
            if (isClosed()) {
                return PlayState.STOP;
            } else if (event.isMoving()) {
                return event.setAndContinue(MonsterAnimations.PMS_WALK);

            } else {
                return event.setAndContinue(MonsterAnimations.PMS_IDLE);

            }
        }).setSoundKeyframeHandler(this::playSounds));

        controllers.add(new AnimationController<>("shoot_controller", state -> PlayState.STOP)
                .triggerableAnim("attack_melee", RawAnimation.begin().thenPlay("animation.pms.attack_melee"))
                .triggerableAnim("close", RawAnimation.begin().thenPlayAndHold("animation.pms.close"))
                .triggerableAnim("open", RawAnimation.begin().thenPlay("animation.pms.boot"))
                .setSoundKeyframeHandler(this::playSounds)
        );
    }

    protected void playSounds(KeyFrameEvent<?, SoundKeyframeData> event) {
        if ("se_impact".equals(event.keyframeData().getSound())) {
            this.playSoundEffect(PomkotsMechs.SE_GASHAN.get(), 1, 32);

            var impactPoint = Utils.computeAoeCenter(this, ATTACK_OFFSET);
            Utils.spawnAoeDustParticles(this.level(), impactPoint, ATTACK_RADIUS, 40);

        } else {
            super.playSounds(event);
        }
    }

    @Override
    protected void fireOpenAnimation() {
        this.triggerAnim("shoot_controller", "open");
    }

    @Override
    protected void fireCloseAnimation() {
        this.triggerAnim("shoot_controller", "close");
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
