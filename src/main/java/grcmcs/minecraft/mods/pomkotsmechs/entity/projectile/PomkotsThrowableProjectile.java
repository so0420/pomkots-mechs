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
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return 0f;

        double distance = player.distanceTo(this);
        if (distance > maxDistance) return 0f;

        float volume = 1.0f - (float)(distance / maxDistance);

        return Mth.clamp(volume, 0f, 1f);
    }
}
