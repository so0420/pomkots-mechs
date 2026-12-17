package grcmcs.minecraft.mods.pomkotsmechs.entity.projectile;

import net.minecraft.world.level.Explosion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

public abstract class PomkotsThrowableProjectile extends ThrowableProjectile {
    protected LivingEntity shooter;
    private float soundEffectVolume = -1;

    public PomkotsThrowableProjectile(EntityType<? extends ThrowableProjectile> entityType, Level world) {
        this(entityType, null, world);
    }

    public PomkotsThrowableProjectile(EntityType<? extends ThrowableProjectile> entityType, LivingEntity shooter, Level world) {
        super(entityType, world);
        this.shooter = shooter;
    }

    @Override
    public void tick() {
        this.soundEffectVolume = -1;
        super.tick();
    }

    /**
     * FIX(26.3): for projectiles that fly through blocks and entities (empty onHitBlock, no discard on hit).
     * 1.20.1 ThrowableProjectile.tick always advanced by the full movement after onHit; 26.3 stops on the hit point, and a
     * projectile resting on a block face is then hit again every tick and no longer advances. Call with the position
     * taken before super.tick() to restore the 1.20.1 movement.
     */
    public static void advancePastHit(net.minecraft.world.entity.Entity projectile, Vec3 start) {
        if (projectile.isRemoved()) return;
        Vec3 expected = start.add(projectile.getDeltaMovement());
        if (!projectile.position().equals(expected)) {
            projectile.setPos(expected);
        }
    }

    private boolean directHit = false;

    public void onHitEntityPublic(Entity entity) {
        this.directHit = true;
        try {
            this.onHitEntity(new EntityHitResult(entity));
        } finally {
            this.directHit = false;
        }
    }

    // FIX(26.3): ThrowableProjectile.tick now moves onto the hit point before onHit; 1.20.1 ran onHit before moving, so
    // position() was the last open-air position of the tick, which oldPosition() (set in commonTick) still holds.
    // onHitEntityPublic is called outside the vanilla tick, where position() meant the same in both versions.
    protected Vec3 legacyHitPosition() {
        return this.directHit ? this.position() : this.oldPosition();
    }

    public float getHitDamage() {
        return 0;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean ignoreExplosion(Explosion explosion) {
        return true;
    }

    public LivingEntity getShooter() {
        return this.shooter;
    }

    protected void playSoundEffect(SoundEvent event) {
        this.playSoundEffect(event, 1.0F);
    }

    protected void playSoundEffect(SoundEvent event, float volume) {
        this.playSoundEffect(event, volume, 64);
    }

    protected void playSoundEffect(SoundEvent event, float volume, double maxDistance) {
        if (this.soundEffectVolume < 0) {
            this.soundEffectVolume = computeVolume(maxDistance);
        }

        if (this.soundEffectVolume > 0) {
            this.level().playLocalSound(this.getX(), this.getY(), this.getZ(), event, SoundSource.PLAYERS, volume * this.soundEffectVolume, 1.0F, false);
        }
    }

    private float computeVolume(double maxDistance) {
        // The sound is only played with playLocalSound, which does nothing on the server. Keep every client class behind
        // this check: a dedicated server crashes when it loads net.minecraft.client.Minecraft.
        if (!this.level().isClientSide()) return 0f;

        return grcmcs.minecraft.mods.pomkotsmechs.client.sound.LocalSoundVolume.compute(this, maxDistance);
    }
}
