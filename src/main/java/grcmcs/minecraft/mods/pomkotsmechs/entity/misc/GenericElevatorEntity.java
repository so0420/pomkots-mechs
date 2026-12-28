package grcmcs.minecraft.mods.pomkotsmechs.entity.misc;

import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import grcmcs.minecraft.mods.pomkotsmechs.entity.PomkotsNoCulling;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.Pmvc01Entity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundSource;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;

import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/** A reusable two-endpoint elevator controlled by GenericElevatorControllerBlockEntity. */
public class GenericElevatorEntity extends LivingEntity implements GeoEntity, PomkotsNoCulling {
    /** Lets the global collision query skip its elevator search. Entities can be constructed on any thread. */
    private static volatile boolean everCreated;
    private static Consumer<GenericElevatorEntity> clientTickHandler = elevator -> { };
    private static final float WIDTH = 6.5F;
    private static final float HEIGHT = 0.5F;
    private static final double MOVE_SPEED = 0.35D;
    private static final double ARRIVAL_DISTANCE = 0.08D;
    // Exactly representable by relative entity position packets (1/4096 block).
    public static final double PLATFORM_Y_OFFSET = 819.0D / 4096.0D;

    private static final EntityDataAccessor<Boolean> MOVING =
            SynchedEntityData.defineId(GenericElevatorEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> FIXED_YAW =
            SynchedEntityData.defineId(GenericElevatorEntity.class, EntityDataSerializers.FLOAT);

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private String controllerId = "";
    private BlockPos startController = BlockPos.ZERO;
    private BlockPos endController = BlockPos.ZERO;
    private BlockPos startPlatform = BlockPos.ZERO;
    private BlockPos endPlatform = BlockPos.ZERO;
    private BlockPos targetController = BlockPos.ZERO;
    private final Map<UUID, Integer> carriedEntityGraceTicks = new HashMap<>();
    // Client riders follow the interpolated platform, which trails the server.
    // Remember actual riders rather than exempting everyone near a moving lift.
    private final Map<UUID, Long> clientRiderSupportUntil = new HashMap<>();
    private long clientRiderSettleUntil = Long.MIN_VALUE;
    private long groundSupportCheckTick = Long.MIN_VALUE;
    private boolean groundSupportCheckResult;
    /** Prevents an occupied small elevator from immediately returning after arrival. */
    private boolean playerDrivenMechAutoTriggerOccupied;

    public GenericElevatorEntity(EntityType<? extends LivingEntity> type, Level level) {
        super(type, level);
        everCreated = true;
        setNoGravity(true);
        setPermanentlyInvulnerable(true);
    }

    /** @return whether any elevator of this kind can exist in this session, in any level */
    public static boolean wasEverCreated() {
        return everCreated;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return LivingEntity.createLivingAttributes()
                .add(Attributes.MAX_HEALTH, 1024.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    /** Installed only from client initialization; the dedicated server keeps the no-op handler. */
    public static void setClientTickHandler(Consumer<GenericElevatorEntity> handler) {
        clientTickHandler = handler == null ? elevator -> { } : handler;
    }

    public void configure(String controllerId, BlockPos start, BlockPos end,
                          BlockPos startPlatform, BlockPos endPlatform, float yaw) {
        this.controllerId = controllerId == null ? "" : controllerId;
        this.startController = start.immutable();
        this.endController = end.immutable();
        this.startPlatform = startPlatform.immutable();
        this.endPlatform = endPlatform.immutable();
        setFixedYaw(yaw);
        setChangedForSync();
    }

    public boolean matchesController(String id) {
        return !controllerId.isEmpty() && controllerId.equals(id);
    }

    /** Used by the shared controller to avoid pairing a normal and large platform. */
    public boolean isLargeVariant() {
        return false;
    }

    /**
     * Odd/fractional platforms are centered on a block, while an even-sized
     * platform is centered on the boundary between blocks.
     */
    public double platformHorizontalCenterOffset() {
        return 0.5D;
    }

    public boolean isMoving() {
        return entityData.get(MOVING);
    }

    public boolean beginMove() {
        if (isMoving()) return false;
        BlockPos destination;
        if (isAtController(startController)) {
            destination = endController;
        } else if (isAtController(endController)) {
            destination = startController;
        } else {
            return false;
        }
        targetController = destination;
        updateClientRiders();
        entityData.set(MOVING, true);
        level().playSound(null, blockPosition(), PomkotsMechs.SE_ELEVATOR.get(),
                SoundSource.BLOCKS, 1.0F, 0.7F);
        setChangedForSync();
        return true;
    }

    public boolean isAtController(BlockPos controllerPos) {
        return position().distanceToSqr(platformPositionForController(controllerPos)) <= 0.25D;
    }

    @Override
    public void tick() {
        setNoGravity(true);
        setDeltaMovement(Vec3.ZERO);
        super.tick();
        lockYaw();
        setDeltaMovement(Vec3.ZERO);
        if (level().isClientSide()) {
            clientTickHandler.accept(this);
            return;
        }
        if (!isMoving()) {
            if (level().getGameTime() > clientRiderSettleUntil) clientRiderSupportUntil.clear();
            stabilizeStationaryContents();
            tickSmallElevatorAutoDeparture();
            return;
        }

        Vec3 target = platformPosition(targetController.equals(startController) ? startPlatform : endPlatform);
        Vec3 difference = target.subtract(position());
        double distance = difference.length();
        Vec3 requested = distance <= MOVE_SPEED
                ? difference : difference.scale(MOVE_SPEED / distance);
        updateClientRiders();
        movePlatformAndContents(requested);

        if (position().distanceToSqr(target) <= ARRIVAL_DISTANCE * ARRIVAL_DISTANCE) {
            Vec3 snap = target.subtract(position());
            movePlatformAndContents(snap);
            entityData.set(MOVING, false);
            clientRiderSettleUntil = level().getGameTime() + 10;
            level().playSound(null, blockPosition(), PomkotsMechs.SE_ELEVATOR.get(),
                    SoundSource.BLOCKS, 1.0F, 0.7F);
            setChangedForSync();
        }
    }

    /**
     * The normal 6.5-block platform doubles as a vehicle-operated lift. Medium
     * and large mission platforms remain controller/redstone-only.
     */
    private void tickSmallElevatorAutoDeparture() {
        if (getType() != PomkotsMechs.GENERIC_ELEVATOR.get()) return;

        boolean occupied = entitiesOnTop().stream().anyMatch(entity ->
                entity instanceof Pmvc01Entity mech
                        && !mech.isBroken()
                        && mech.getDrivingPassenger() instanceof Player player
                        && player.isAlive());

        if (occupied && !playerDrivenMechAutoTriggerOccupied) {
            playerDrivenMechAutoTriggerOccupied = true;
            beginMove();
        } else if (!occupied) {
            // Re-arm only after the player-driven mech has left the platform.
            playerDrivenMechAutoTriggerOccupied = false;
        }
    }

    private void updateClientRiders() {
        if (!(level() instanceof ServerLevel serverLevel)) return;
        long now = level().getGameTime();
        AABB platform = getBoundingBox();
        clientRiderSupportUntil.entrySet().removeIf(entry -> entry.getValue() < now);
        for (ServerPlayer player : serverLevel.players()) {
            AABB box = player.getBoundingBox();
            double gap = box.minY - platform.maxY;
            boolean remembered = clientRiderSupportUntil.containsKey(player.getUUID());
            if (player.isSpectator() || player.isPassenger() || !player.isAlive()
                    || box.maxX <= platform.minX || box.minX >= platform.maxX
                    || box.maxZ <= platform.minZ || box.minZ >= platform.maxZ
                    || gap > 0.5D || gap < (remembered ? -2.5D : -0.25D)) {
                clientRiderSupportUntil.remove(player.getUUID());
                continue;
            }
            clientRiderSupportUntil.put(player.getUUID(), now + 10);
        }
    }

    /** Only the tracked rider's own moving platform is ignored, never blocks. */
    public boolean usesClientRiderCollision(Entity entity) {
        if (!(entity instanceof ServerPlayer player) || player.isPassenger() || !player.isAlive()) return false;
        long now = level().getGameTime();
        if (!isMoving() && now > clientRiderSettleUntil) return false;
        if (clientRiderSupportUntil.getOrDefault(player.getUUID(), Long.MIN_VALUE) < now) return false;
        AABB box = player.getBoundingBox();
        AABB platform = getBoundingBox();
        double gap = box.minY - platform.maxY;
        return box.maxX > platform.minX && box.minX < platform.maxX
                && box.maxZ > platform.minZ && box.minZ < platform.maxZ
                && gap >= -2.5D && gap <= 0.5D;
    }

    private void stabilizeStationaryContents() {
        AABB platform = getBoundingBox();
        double platformTop = platform.maxY;
        for (Entity entity : level().getEntities(this, platform.inflate(0, 1.25D, 0))) {
            if (entity instanceof ServerPlayer || entity.isRemoved()
                    || entity instanceof HorizontalGateEntity || entity.isPassenger()
                    || entity.getDeltaMovement().y > 0.05D) continue;
            double correction = platformTop - entity.getBoundingBox().minY;
            AABB box = entity.getBoundingBox();
            if (correction <= 1.0E-5D || correction > 1.25D
                    || box.maxX <= platform.minX || box.minX >= platform.maxX
                    || box.maxZ <= platform.minZ || box.minZ >= platform.maxZ
                    || !level().noCollision(entity, box.move(0, correction, 0).deflate(0.001D))) continue;
            if (Math.abs(correction) > 1.0E-5D) {
                entity.setPos(entity.getX(), entity.getY() + correction, entity.getZ());
            }
            Vec3 velocity = entity.getDeltaMovement();
            entity.setDeltaMovement(velocity.x, 0.0D, velocity.z);
            entity.setOnGround(true);
            entity.fallDistance = 0.0F;
        }
    }

    private void movePlatformAndContents(Vec3 requested) {
        if (requested.lengthSqr() < 1.0E-10D) return;
        Set<Entity> carried = entitiesOnTop();
        Vec3 before = position();
        move(MoverType.SELF, requested);
        Vec3 actual = position().subtract(before);
        if (actual.lengthSqr() < 1.0E-10D) return;
        for (Entity entity : carried) {
            // LocalPlayer is moved from the client using the platform's rendered delta.
            // Moving it here as well causes server correction and client prediction to fight.
            if (!entity.isRemoved() && !(entity instanceof ServerPlayer)) {
                entity.move(MoverType.SHULKER_BOX, actual);
                Vec3 velocity = entity.getDeltaMovement();
                if (velocity.y <= 0.0D) {
                    entity.setDeltaMovement(velocity.x, 0.0D, velocity.z);
                    entity.setOnGround(true);
                    entity.fallDistance = 0.0F;
                }
            }
        }
    }

    private Set<Entity> entitiesOnTop() {
        AABB box = getBoundingBox();
        AABB search = new AABB(
                box.minX - 0.35D, box.maxY - 0.75D, box.minZ - 0.35D,
                box.maxX + 0.35D, box.maxY + 3.0D, box.maxZ + 0.35D);
        Set<Entity> roots = new LinkedHashSet<>();
        carriedEntityGraceTicks.replaceAll((uuid, ticks) -> ticks - 1);
        for (Entity entity : level().getEntities(this, search,
                candidate -> !candidate.isSpectator()
                        && !candidate.isRemoved()
                        && !(candidate instanceof HorizontalGateEntity))) {
            Entity root = entity.getRootVehicle();
            AABB rootBox = root.getBoundingBox();
            if (root != this
                    && !isJumpingAway(root, box)
                    && rootBox.maxY > box.maxY - 0.75D
                    && rootBox.minY <= box.maxY + 0.75D) {
                roots.add(root);
                boolean newlyCarried = !carriedEntityGraceTicks.containsKey(root.getUUID());
                carriedEntityGraceTicks.put(root.getUUID(), 6);
                if (newlyCarried && !(root instanceof ServerPlayer)
                        && rootBox.minY < box.maxY
                        && rootBox.minY >= box.maxY - 1.25D) {
                    root.setPos(root.getX(), box.maxY, root.getZ());
                }
            }
        }
        if (level() instanceof ServerLevel serverLevel) {
            Iterator<Map.Entry<UUID, Integer>> iterator = carriedEntityGraceTicks.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<UUID, Integer> entry = iterator.next();
                Entity entity = serverLevel.getEntity(entry.getKey());
                if (entry.getValue() <= 0 || entity == null || entity.isRemoved()
                        || entity instanceof HorizontalGateEntity
                        || isJumpingAway(entity, box)
                        || !isStillNearPlatform(entity, box)) {
                    iterator.remove();
                } else {
                    roots.add(entity);
                }
            }
        }
        return roots;
    }

    private static boolean isJumpingAway(Entity entity, AABB platformBox) {
        // Vehicles and mobs can receive upward velocity from the rising platform itself.
        // Only a standalone player is detached by this server-side fallback.
        return entity instanceof ServerPlayer
                && entity.getDeltaMovement().y > 0.05D
                && entity.getBoundingBox().minY >= platformBox.maxY - 0.05D;
    }

    private static boolean isStillNearPlatform(Entity entity, AABB platformBox) {
        AABB entityBox = entity.getBoundingBox();
        boolean horizontalOverlap = entityBox.maxX >= platformBox.minX - 0.75D
                && entityBox.minX <= platformBox.maxX + 0.75D
                && entityBox.maxZ >= platformBox.minZ - 0.75D
                && entityBox.minZ <= platformBox.maxZ + 0.75D;
        return horizontalOverlap
                && entityBox.minY >= platformBox.maxY - 1.25D
                && entityBox.minY <= platformBox.maxY + 3.5D;
    }

    private Vec3 platformPositionForController(BlockPos controller) {
        return platformPosition(controller.equals(startController) ? startPlatform : endPlatform);
    }

    private Vec3 platformPosition(BlockPos platform) {
        double horizontalOffset = platformHorizontalCenterOffset();
        return new Vec3(
                platform.getX() + horizontalOffset,
                platform.getY() + PLATFORM_Y_OFFSET,
                platform.getZ() + horizontalOffset);
    }

    public boolean isStoppedOnGround() {
        if (isMoving()) return false;
        long gameTime = level().getGameTime();
        if (groundSupportCheckTick == gameTime) return groundSupportCheckResult;
        groundSupportCheckTick = gameTime;
        AABB box = getBoundingBox();
        AABB supportProbe = new AABB(
                box.minX + 0.1D, box.minY - 0.35D, box.minZ + 0.1D,
                box.maxX - 0.1D, box.minY + 0.05D, box.maxZ - 0.1D);
        groundSupportCheckResult = level().getBlockCollisions(this, supportProbe).iterator().hasNext();
        return groundSupportCheckResult;
    }

    public void setFixedYaw(float yaw) {
        entityData.set(FIXED_YAW, yaw);
        lockYaw();
        refreshDimensions();
        // refreshDimensions() recreates a square horizontal box from
        // EntityDimensions. LargeElevatorEntity overrides makeBoundingBox() to
        // restore its real 32 x 16 rectangular footprint.
        setBoundingBox(makeBoundingBox());
    }

    private void lockYaw() {
        float yaw = entityData.get(FIXED_YAW);
        setYRot(yaw);
        yRotO = yaw;
        yBodyRot = yaw;
        yBodyRotO = yaw;
        yHeadRot = yaw;
        yHeadRotO = yaw;
    }

    private void setChangedForSync() {
        needsSync = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MOVING, false);
        builder.define(FIXED_YAW, 0.0F);
    }

    @Override
    public void addAdditionalSaveData(ValueOutput tag) {
        super.addAdditionalSaveData(tag);
        tag.putString(PomkotsMechs.nbtName("ElevatorControllerId"), controllerId);
        tag.putLong(PomkotsMechs.nbtName("ElevatorStartPos"), startController.asLong());
        tag.putLong(PomkotsMechs.nbtName("ElevatorEndPos"), endController.asLong());
        tag.putLong(PomkotsMechs.nbtName("ElevatorStartPlatformPos"), startPlatform.asLong());
        tag.putLong(PomkotsMechs.nbtName("ElevatorEndPlatformPos"), endPlatform.asLong());
        tag.putLong(PomkotsMechs.nbtName("ElevatorTargetPos"), targetController.asLong());
        tag.putBoolean(PomkotsMechs.nbtName("ElevatorMoving"), isMoving());
        tag.putFloat(PomkotsMechs.nbtName("ElevatorYaw"), entityData.get(FIXED_YAW));
    }

    @Override
    public void readAdditionalSaveData(ValueInput tag) {
        super.readAdditionalSaveData(tag);
        controllerId = tag.getStringOr(PomkotsMechs.nbtName("ElevatorControllerId"), "");
        startController = BlockPos.of(tag.getLongOr(PomkotsMechs.nbtName("ElevatorStartPos"), 0L));
        endController = BlockPos.of(tag.getLongOr(PomkotsMechs.nbtName("ElevatorEndPos"), 0L));
        startPlatform = BlockPos.of(tag.getLongOr(PomkotsMechs.nbtName("ElevatorStartPlatformPos"), 0L));
        endPlatform = BlockPos.of(tag.getLongOr(PomkotsMechs.nbtName("ElevatorEndPlatformPos"), 0L));
        targetController = BlockPos.of(tag.getLongOr(PomkotsMechs.nbtName("ElevatorTargetPos"), 0L));
        entityData.set(MOVING, tag.getBooleanOr(PomkotsMechs.nbtName("ElevatorMoving"), false));
        setFixedYaw(tag.getFloatOr(PomkotsMechs.nbtName("ElevatorYaw"), 0.0F));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("basic_move", 0,
                state -> state.setAndContinue(
                        RawAnimation.begin().thenPlay("animation.elevator.idle"))));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }
    // Ground support must not remove the platform's top collision: clients
    // otherwise fall through it and fight the rider's penetration correction.
    @Override public boolean canBeCollidedWith(Entity other) { return true; }
    @Override public boolean isPushable() { return false; }
    @Override protected void pushEntities() { }
    @Override public PushReaction getPistonPushReaction() { return PushReaction.IGNORE_ENTITY; }
    @Override public boolean isInWall() { return false; }
    @Override protected boolean isAffectedByBlocks() { return false; } // PORT-NOTE(26.3): was checkInsideBlocks() { }
    @Override public boolean isAffectedByFluids() { return false; }
    @Override public int decreaseAirSupply(int air) { return air; }
    @Override protected EntityDimensions getDefaultDimensions(Pose pose) { return EntityDimensions.fixed(WIDTH, HEIGHT); }
    @Override public ItemStack getItemBySlot(EquipmentSlot slot) { return ItemStack.EMPTY; }
    @Override public void setItemSlot(EquipmentSlot slot, ItemStack stack) { }
    @Override public HumanoidArm getMainArm() { return HumanoidArm.RIGHT; }
    @Override public boolean shouldBeSaved() { return false; }

}
