package grcmcs.minecraft.mods.pomkotsmechs.client.particles;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

public class DustHeavyParticle extends SingleQuadParticle {
    private final SpriteSet spriteSet;

    public DustHeavyParticle(ClientLevel level, double x, double y, double z,
                             double vx, double vy, double vz, SpriteSet spriteSet) {
        super(level, x, y, z, vx, vy, vz, spriteSet.first());

        // 見た目設定
        this.rCol = 0.1f;
        this.gCol = 0.1f;
        this.bCol = 0.1f;
        this.alpha = 1f;
        this.lifetime = 10;
        this.hasPhysics = false;
        this.gravity = 0.5f;
        this.spriteSet = spriteSet;

        this.setSpriteFromAge(spriteSet);
    }

    @Override
    protected SingleQuadParticle.Layer getLayer() {
        return SingleQuadParticle.Layer.TRANSLUCENT;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet spriteSet;

        public Provider(SpriteSet spriteSet) {
            this.spriteSet = spriteSet;
        }

        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            SingleQuadParticle p = new DustHeavyParticle(worldIn, x, y, z, xSpeed, ySpeed, zSpeed, this.spriteSet);
            p.setLifetime((int)(5 * Math.random()) + 5);
            p.scale(0.5F);
            return p;
        }
    }
}
