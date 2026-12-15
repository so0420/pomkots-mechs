package grcmcs.minecraft.mods.pomkotsmechs.entity.monster.carrier;

import java.util.Optional;
import com.mojang.serialization.Codec;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.entity.EntitySpawnReason;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.event.RaidControllerEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.event.RaidObjectiveEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.GenericPomkotsMonster;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.GenericPomkotsMonsterPercistant;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.BaseBossEntity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.carrier.goal.NearestEntityTargetGoal;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.carrier.goal.StraightRushGoal;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.ExplosionEntity;
import grcmcs.minecraft.mods.pomkotsmechs.mission.event.MissionSpawnContext;
import grcmcs.minecraft.mods.pomkotsmechs.mission.event.MissionSpawnSource;
import grcmcs.minecraft.mods.pomkotsmechs.mission.support.MissionSpawnTrackingService;
import grcmcs.minecraft.mods.pomkotsmechs.util.Utils;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;

import com.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Pmc01Entity extends GenericPomkotsMonsterPercistant implements GeoEntity, GeoAnimatable, MissionSpawnSource {
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    private static final int MAX_LIVING_TICK = 600;
    private static final int MAX_LIVING_TICK_AFTER_DROPPED = 60;

    public static final float DEFAULT_SCALE = 1.0f;
    public RaidControllerEntity raidControllerEntity = null;
    public UUID raidControllerEntityUUID = null;
    private int countDownForDiscard = -1;

    private float dropDistance = 100;
    private Vec3 missionFlightTarget;
    private Vec3 missionDropTrigger;
    private MissionSpawnContext missionSpawnContext;

    public Pmc01Entity(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
        this.setNoGravity(true);
        this.alwaysLookAtTarget = false;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();

        this.goalSelector.addGoal(1, new StraightRushGoal(this, 2));
        this.targetSelector.addGoal(1, new NearestEntityTargetGoal(this, RaidObjectiveEntity.class, false));
        this.targetSelector.addGoal(2, new NearestEntityTargetGoal(this, Player.class, false));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("basic_move", 0, event -> {
            if (event.isMoving()) {
                return event.setAndContinue(RawAnimation.begin().thenLoop("animation.pmc01.flying"));
            } else {
                return event.setAndContinue(RawAnimation.begin().thenLoop("animation.pmc01.idle"));
            }
        }));
    }

    protected void updateRotationBasedOnVelocity() {
        Vec3 vel = this.getDeltaMovement();

        if (vel.lengthSqr() > 0.0001) {
            float yaw = (float) Math.toDegrees(Math.atan2(vel.x, vel.z));
//            float yaw = (float) (Math.atan2(vel.z, vel.x) * 180.0 / Math.PI) - 90.0F;
            this.setYRot(yaw);        // エンティティ基本角度
            this.yRotO = yaw;         // 前フレーム角度を同期

            this.setYBodyRot(yaw);    // モブの体
            this.yBodyRotO = yaw;

            this.setYHeadRot(yaw);    // 頭
            this.yHeadRotO = yaw;
        }
    }

    @Override
    public void tick() {
        this.setNoGravity(true);

        super.tick();

        if (this.isServerSide()) {
            if (tickCount > MAX_LIVING_TICK) {
                if (this.container != null) {
                    MissionSpawnTrackingService.discardSpawnedChild(this, this.container);
                }
                this.discard();
            }

            if (raidControllerEntityUUID != null && raidControllerEntity == null) {
                raidControllerEntity = (RaidControllerEntity) ((ServerLevel)this.level()).getEntity(raidControllerEntityUUID);
            }

            if (!"".equals(containerType) && containerUUID == null) {
                var type = Utils.getEntityType(containerType);
                if (type != null) {
                    Entity entity = type.get().create(this.level(), EntitySpawnReason.MOB_SUMMONED);

                    entity.setPos(this.position());

                    if (!this.level().addFreshEntity(entity)) {
                        entity.discard();
                        return;
                    }
                    this.containerUUID = entity.getUUID();
                    this.container = entity;

                    if (entity instanceof GenericPomkotsMonster pomkots) {
                        pomkots.setInRaid(this.isInRaid);
                        pomkots.setInEvent(this.isInEvent());
                        pomkots.setModifiers(healthModifier, attackModifier);
                    }

                    if (raidControllerEntity != null) {
                        raidControllerEntity.addSpawnedEntity(entity);

                        if (entity instanceof Pmc02Entity pmc02) {
                            pmc02.raidControllerEntityUUID = raidControllerEntity.getUUID();
                            pmc02.raidControllerEntity = raidControllerEntity;
                        }
                    }
                    MissionSpawnTrackingService.registerSpawnedChild(this, entity);
                }
                containerType = "";
            }

            if (containerUUID != null && container == null) {
                var c = ((ServerLevel)this.level()).getEntity(containerUUID);
                if (c != null) {
                    this.container = c;
                }
            }

            if (this.container != null) {
                if (this.container instanceof BaseBossEntity boss) {
                    boss.isCarrying = true;
                } else if (this.container instanceof Pmc02Entity cont) {
                    cont.isCarrying = true;
                    cont.setSpawnTargetMobs(spawnTargetMobs);
                }

                var pos = this.position();
                this.container.setPos(pos.x, pos.y - 10, pos.z);

                var yaw = this.getYRot();
                container.setYRot(yaw);
                container.yRotO = yaw;
                if (container instanceof LivingEntity living) {
                    living.setYBodyRot(yaw);
                    living.yBodyRotO = yaw;
                    living.setYHeadRot(yaw);
                    living.yHeadRotO = yaw;
                }

                if (this.container != null
                        && hasReachedDropTrigger()
                        && isBelowGroundNotWater(this.level(), this.blockPosition())
                ) {
                    if (this.container instanceof Mob mob) {
                        mob.setTarget(this.getTarget());
                    }
                    this.container = null;
                    this.containerUUID = null;
                    this.countDownForDiscard = MAX_LIVING_TICK_AFTER_DROPPED;
                }
            }

            if (countDownForDiscard > 0) {
                countDownForDiscard--;
            } else if (countDownForDiscard == 0) {
                this.discard();
            }
        }
    }

    public static boolean isFartherThanXZ(Entity a, Entity b, double n) {
        double dx = a.getX() - b.getX();
        double dz = a.getZ() - b.getZ();
        double distSqr = dx * dx + dz * dz;
        return distSqr >= n * n; // 距離n以上ならtrue
    }

    private static boolean isFartherThanXZ(Vec3 a, Vec3 b, double n) {
        double dx = a.x - b.x;
        double dz = a.z - b.z;
        return dx * dx + dz * dz >= n * n;
    }

    private boolean hasReachedDropTrigger() {
        if (missionDropTrigger != null) {
            return !isFartherThanXZ(position(), missionDropTrigger, dropDistance);
        }
        return getTarget() != null && !isFartherThanXZ(this, getTarget(), dropDistance);
    }

    public void setMissionFlightTarget(Vec3 target) {
        missionFlightTarget = target;
    }

    public boolean hasMissionFlightTarget() {
        return missionFlightTarget != null;
    }

    public Vec3 getMissionFlightTarget() {
        return missionFlightTarget;
    }

    public void setMissionDropTrigger(Vec3 position, float xzDistance) {
        missionDropTrigger = position;
        dropDistance = Math.max(0.0F, xzDistance);
    }

    public float getDropDistance() {
        return dropDistance;
    }

    public static boolean isBelowGroundNotWater(Level level, BlockPos startPos) {
        // 下方向にスキャン
        for (int y = startPos.getY(); y >= level.getMinY(); y--) {
            BlockPos checkPos = new BlockPos(startPos.getX(), y, startPos.getZ());
            BlockState state = level.getBlockState(checkPos);

            if (!state.isAir()) {
                // 最初にぶつかったブロックが水じゃなければtrue
                return !state.getFluidState().is(FluidTags.WATER);
            }
        }
        // 全部空気 or ワールド下限まで何もなかった
        return false;
    }

    protected Entity container = null;
    public String containerType = "";
    protected UUID containerUUID = null;

    private List<String> spawnTargetMobs = new ArrayList<>();

    @Override
    public void addAdditionalSaveData(ValueOutput compound) {
        super.addAdditionalSaveData(compound);
        compound.putString(PomkotsMechs.nbtName("ContainerType"), containerType);
        compound.putFloat(PomkotsMechs.nbtName("DropDistance"), dropDistance);
        if (missionFlightTarget != null) {
            compound.putDouble(PomkotsMechs.nbtName("MissionFlightTargetX"), missionFlightTarget.x);
            compound.putDouble(PomkotsMechs.nbtName("MissionFlightTargetY"), missionFlightTarget.y);
            compound.putDouble(PomkotsMechs.nbtName("MissionFlightTargetZ"), missionFlightTarget.z);
        }
        if (missionDropTrigger != null) {
            compound.putDouble(PomkotsMechs.nbtName("MissionDropTriggerX"), missionDropTrigger.x);
            compound.putDouble(PomkotsMechs.nbtName("MissionDropTriggerY"), missionDropTrigger.y);
            compound.putDouble(PomkotsMechs.nbtName("MissionDropTriggerZ"), missionDropTrigger.z);
        }

        if (containerUUID != null) {
            compound.store(PomkotsMechs.nbtName("ContainerUUID"), UUIDUtil.CODEC, containerUUID);
        } else {
            compound.discard(PomkotsMechs.nbtName("ContainerUUID"));
        }

        if (raidControllerEntityUUID != null) {
            compound.store(PomkotsMechs.nbtName("RaidControllerEntityUUID"), UUIDUtil.CODEC, raidControllerEntityUUID);
        } else {
            compound.discard(PomkotsMechs.nbtName("RaidControllerEntityUUID"));
        }

        ValueOutput.TypedOutputList<String> list = compound.list(PomkotsMechs.nbtName("SpawnTargetMobs"), Codec.STRING);
        for (String type : spawnTargetMobs) {
            list.add(type);
        }
        if (missionSpawnContext != null) {
            compound.store(PomkotsMechs.nbtName("MissionSpawnContext"), CompoundTag.CODEC, missionSpawnContext.save());
        }
    }

    @Override
    public void readAdditionalSaveData(ValueInput compound) {
        super.readAdditionalSaveData(compound);

        if (compound.contains(PomkotsMechs.nbtName("ContainerType"))) {
            containerType = compound.getStringOr(PomkotsMechs.nbtName("ContainerType"), "");
        } else {
            containerType = "";
        }

        if (compound.contains(PomkotsMechs.nbtName("ContainerUUID"))) {
            containerUUID = compound.read(PomkotsMechs.nbtName("ContainerUUID"), UUIDUtil.CODEC).orElse(null);
        } else {
            containerUUID = null;
        }

        if (compound.contains(PomkotsMechs.nbtName("RaidControllerEntityUUID"))) {
            raidControllerEntityUUID = compound.read(PomkotsMechs.nbtName("RaidControllerEntityUUID"), UUIDUtil.CODEC).orElse(null);
        } else {
            raidControllerEntityUUID = null;
        }

        if (compound.contains(PomkotsMechs.nbtName("SpawnTargetMobs"))) {
            spawnTargetMobs.clear();
            for (String t : compound.listOrEmpty(PomkotsMechs.nbtName("SpawnTargetMobs"), Codec.STRING)) {
                spawnTargetMobs.add(t);
            }
        }

        if (compound.contains(PomkotsMechs.nbtName("DropDistance"))) {
            dropDistance = compound.getFloatOr(PomkotsMechs.nbtName("DropDistance"), 0.0F);
        } else {
            dropDistance = 100F;
        }

        missionFlightTarget = readNumericVec3(compound,
                PomkotsMechs.nbtName("MissionFlightTargetX"),
                PomkotsMechs.nbtName("MissionFlightTargetY"),
                PomkotsMechs.nbtName("MissionFlightTargetZ"));

        missionDropTrigger = readNumericVec3(compound,
                PomkotsMechs.nbtName("MissionDropTriggerX"),
                PomkotsMechs.nbtName("MissionDropTriggerY"),
                PomkotsMechs.nbtName("MissionDropTriggerZ"));

        if (compound.contains(PomkotsMechs.nbtName("MonsterHealthModifier"))) {
            healthModifier = compound.getFloatOr(PomkotsMechs.nbtName("MonsterHealthModifier"), 0.0F);
        } else {
            healthModifier = 1.0F;
        }
        if (compound.contains(PomkotsMechs.nbtName("MissionSpawnContext"))) {
            missionSpawnContext = compound.read(PomkotsMechs.nbtName("MissionSpawnContext"), CompoundTag.CODEC)
                    .map(MissionSpawnContext::load).orElse(null);
        } else {
            missionSpawnContext = null;
        }
    }

    private static Vec3 readNumericVec3(ValueInput compound, String keyX, String keyY, String keyZ) {
        Optional<Double> x = compound.read(keyX, Codec.DOUBLE);
        Optional<Double> y = compound.read(keyY, Codec.DOUBLE);
        Optional<Double> z = compound.read(keyZ, Codec.DOUBLE);
        return x.isPresent() && y.isPresent() && z.isPresent() ? new Vec3(x.get(), y.get(), z.get()) : null;
    }

    @Override
    public boolean hasPendingMissionSpawns() {
        return !containerType.isEmpty();
    }

    @Override
    public MissionSpawnContext getMissionSpawnContext() {
        return missionSpawnContext;
    }

    @Override
    public void setMissionSpawnContext(MissionSpawnContext context) {
        missionSpawnContext = context;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (reason.shouldDestroy()) MissionSpawnTrackingService.completeSource(this);
        super.remove(reason);
    }

    @Override
    protected void tickDeath() {
        ++this.deathTime;
        if (this.deathTime == 10) {
            if (isServerSide()) {
                var level = this.level();
                ExplosionEntity e = new ExplosionEntity(PomkotsMechs.EXPLOSION.get(), level);
                e.setPos(this.position());
                level.addFreshEntity(e);

                if (this.container != null) {
                    MissionSpawnTrackingService.discardSpawnedChild(this, this.container);
                    this.container = null;
                    this.containerUUID = null;
                }
            }

            this.remove(RemovalReason.KILLED);
        }
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    @Override
    public String getMechName() {
        return "pmc01";
    }

    @Override
    protected void doAttack() {

    }

    @Override
    protected int getMaxAttackCooltime() {
        return 20;
    }
}


