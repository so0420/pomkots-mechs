package grcmcs.minecraft.mods.pomkotsmechs.client.particles;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import net.minecraft.util.RandomSource;

@Environment(EnvType.CLIENT)
public class MagazineParticle extends SingleQuadParticle {
    private final SpriteSet spriteSet;
    private float rollSpeed = 0;

    protected MagazineParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet spriteSet, float rollSpeed) {
        super(level, x, y, z, vx, vy, vz, spriteSet.first());
        this.spriteSet = spriteSet;
        this.lifetime = 20;
        this.gravity = 0.9F;
        this.setSpriteFromAge(spriteSet);
        this.rollSpeed = rollSpeed;
        this.hasPhysics = false;
    }

    public void tick() {
        if (this.rollSpeed != 0) {
            this.oRoll = this.roll;
            this.roll += this.rollSpeed;
        }

        super.tick();
    }


    @Override
    protected SingleQuadParticle.Layer getLayer() {
        return SingleQuadParticle.Layer.OPAQUE;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet spriteSet;

        public Provider(SpriteSet spriteSet) {
            this.spriteSet = spriteSet;
        }

        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            SingleQuadParticle p = new MagazineParticle(worldIn, x, y, z, xSpeed, ySpeed, zSpeed, this.spriteSet, 0);
            p.scale(2.5F);

            p.setLifetime(20);
            return p;
        }
    }

    public static class ProviderR implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet spriteSet;

        public ProviderR(SpriteSet spriteSet) {
            this.spriteSet = spriteSet;
        }

        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            SingleQuadParticle p = new MagazineParticle(worldIn, x, y, z, xSpeed, ySpeed, zSpeed, this.spriteSet, -0.1F);
            p.scale(2.5F);

            p.setLifetime(20);
            return p;
        }
    }

    public static class ProviderL implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet spriteSet;

        public ProviderL(SpriteSet spriteSet) {
            this.spriteSet = spriteSet;
        }

        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            SingleQuadParticle p = new MagazineParticle(worldIn, x, y, z, xSpeed, ySpeed, zSpeed, this.spriteSet, 0.1F);
            p.scale(2.5F);

            p.setLifetime(20);
            return p;
        }
    }
}
