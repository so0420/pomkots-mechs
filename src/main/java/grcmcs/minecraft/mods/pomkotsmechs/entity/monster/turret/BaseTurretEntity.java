package grcmcs.minecraft.mods.pomkotsmechs.entity.monster.turret;

import java.util.Optional;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.GenericPomkotsMonster;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.GenericPomkotsMonsterPercistant;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.carrier.goal.NearestEntityTargetGoal;
import grcmcs.minecraft.mods.pomkotsmechs.entity.npc.pilot.PilotDisposition;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.Pmvc01Entity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animation.state.KeyFrameEvent;
import com.geckolib.cache.animation.keyframeevent.SoundKeyframeData;

import java.util.function.Predicate;
import java.util.Locale;

// Charging Mob
public abstract class BaseTurretEntity extends GenericPomkotsMonsterPercistant implements GeoEntity, GeoAnimatable {

    public enum TargetEntityType {
        PLAYER(0, "player"),
        POMKOTS_MONSTERS(1, "hostile_mechs"),
        HOSTILE_MOBS(2, "hostile_mobs"),
        ALLIED_MECHS(3, "allied_mechs");

        private final int num;
        private final String serializedName;

        TargetEntityType(int num, String serializedName) {
            this.num = num;
            this.serializedName = serializedName;
        }

        public static TargetEntityType of(int num) {
            if (num < 0) return PLAYER;
            for (TargetEntityType type : values()) {
                if (type.num == num) return type;
            }
            return PLAYER;
        }

        public int getNum() {
            return num;
        }

        public String getSerializedName() {
            return serializedName;
        }

        public static TargetEntityType of(String value) {
            String normalized = value.trim().toLowerCase(Locale.ROOT);
            return switch (normalized) {
                case "player", "players" -> PLAYER;
                case "hostile_mechs", "enemy_mechs", "pomkots_monsters" -> POMKOTS_MONSTERS;
                case "hostile_mobs" -> HOSTILE_MOBS;
                case "allied_mechs", "friendly_mechs" -> ALLIED_MECHS;
                default -> {
                    PomkotsMechs.LOGGER.warn(
                            "Unknown turret target entity type '{}'; falling back to player", value);
                    yield PLAYER;
                }
            };
        }
    }

    protected TargetEntityType targetEntityType = TargetEntityType.PLAYER;

    public void setTargetEntityType(TargetEntityType type) {
        this.targetEntityType = type;
    }

    public BaseTurretEntity(EntityType<? extends GenericPomkotsMonster> entityType, Level world) {
        super(entityType, world);

        this.getAttribute(Attributes.STEP_HEIGHT).setBaseValue(getMechData().maxStepUp);
        this.setSpeed(getMechData().speed);
        this.setPersistenceRequired();
        this.setNoGravity(false);
        this.setYRot(0F);
//        this.noCulling = true;
    }

    public void tick() {
        if (firstTick) {
            registerTargetSelectorGoals();

            if (targetEntityType == TargetEntityType.POMKOTS_MONSTERS) {
                this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(mechData.health * 1.5);
                this.setHealth(mechData.health * 1.5F);
            }
        }
        super.tick();
    }

    protected void registerTargetSelectorGoals() {
        if (this.targetEntityType == TargetEntityType.POMKOTS_MONSTERS) {
            this.targetSelector.addGoal(1, new NearestEntityTargetGoal<>(this, GenericPomkotsMonster.class, false,
                    livingEntity -> !(livingEntity instanceof BaseTurretEntity)));
        } else if (this.targetEntityType == TargetEntityType.ALLIED_MECHS) {
            this.targetSelector.addGoal(1, new NearestEntityTargetGoal<>(this, Pmvc01Entity.class, false,
                    livingEntity -> livingEntity instanceof Pmvc01Entity mech
                            && mech.getDrivingPassenger() != null
                            && !PilotDisposition.hasHostilePilot(mech)
                            && !mech.isBroken()));
        } else {
            this.targetSelector.addGoal(1, new NearestEntityTargetGoal<>(this, Player.class, false, false));
        }
    }

    public abstract void startActionAnimation();
    public abstract void stopActionAnimation();

    @Override
    public boolean causeFallDamage(double f1, float f2, DamageSource damageSource) {
        return false;
    }

    @Override
    public void travel(Vec3 pos) {
    }

    @Override
    public int getMaxAttackCooltime() {
        return 10;
    }

    public static boolean canSpawn(EntityType<BaseTurretEntity> type, ServerLevelAccessor world, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
        return GenericPomkotsMonster.canSpawnCommon(type, world, reason, pos, random);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!player.level().isClientSide() && player.isCreative() && player.isShiftKeyDown()) {
            this.rotateToTarget(player);
            return InteractionResult.SUCCESS;
        }

        return super.mobInteract(player, hand);
    }

    protected void registerAnimationSoundHandlers(KeyFrameEvent<?, SoundKeyframeData> event) {
        if ("small_canon".equals(event.keyframeData().getSound())) {
            this.playSoundEffect(PomkotsMechs.SE_SHOTGUN.get());
        } else if ("missile".equals(event.keyframeData().getSound())) {
            this.playSoundEffect(PomkotsMechs.SE_MISSILE_EVENT.get());
        } else if ("missile_large".equals(event.keyframeData().getSound())) {
            this.playSoundEffect(PomkotsMechs.SE_MISSILE_EVENT.get());
        } else if ("large_canon".equals(event.keyframeData().getSound())) {
            this.playSoundEffect(PomkotsMechs.SE_GRENADE_EVENT.get());
        }
    }

    @Override
    public void readAdditionalSaveData(ValueInput compound) {
        super.readAdditionalSaveData(compound);

        String key = PomkotsMechs.nbtName("TargetEntityType");
        Optional<String> typeName = compound.getString(key);
        if (typeName.isPresent()) {
            this.targetEntityType = TargetEntityType.of(typeName.get());
        } else {
            // PORT-NOTE(26.3): probe the numeric form only when the string form is absent (a type-mismatched
            // getInt is logged as a serialization error by ValueInput)
            compound.getInt(key).ifPresent(id -> this.targetEntityType = TargetEntityType.of(id));
        }
    }

    @Override
    public void addAdditionalSaveData(ValueOutput compound) {
        super.addAdditionalSaveData(compound);
        compound.putString(
                PomkotsMechs.nbtName("TargetEntityType"),
                this.targetEntityType.getSerializedName());
    }
}

