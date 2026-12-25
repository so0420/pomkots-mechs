package grcmcs.minecraft.mods.pomkotsmechs.client.particles;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

/** Flamethrower jet: keeps the velocity it is given, grows and cools from white-yellow to dark red. */
@Environment(EnvType.CLIENT)
public class FlameJetParticle extends SingleQuadParticle {
    private final float startSize;
    private final float endSize;

    protected FlameJetParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet spriteSet) {
        super(level, x, y, z, spriteSet.get(level.getRandom()));
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.gravity = -0.03F;
        this.friction = 0.94F;
        this.hasPhysics = true;
        this.lifetime = 13 + this.random.nextInt(5);
        this.startSize = 0.45F + this.random.nextFloat() * 0.2F;
        this.endSize = 2.2F + this.random.nextFloat() * 0.9F;
        this.quadSize = this.startSize;
        this.roll = this.random.nextFloat() * 6.2831855F;
        this.oRoll = this.roll;
    }

    @Override
    public void tick() {
        super.tick();
        float life = Math.min(1.0F, (float) this.age / (float) this.lifetime);
        this.quadSize = this.startSize + (this.endSize - this.startSize) * (float) Math.sqrt(life);
        this.rCol = 1.0F - 0.55F * life * life;
        this.gCol = 1.0F - 0.75F * life;
        this.bCol = 0.85F - 0.7F * Math.min(1.0F, life * 2.0F);
        this.alpha = life < 0.6F ? 0.95F : 0.95F * (1.0F - (life - 0.6F) / 0.4F);
    }

    @Override
    protected SingleQuadParticle.Layer getLayer() {
        return SingleQuadParticle.Layer.TRANSLUCENT;
    }

    @Override
    public int getLightCoords(float partialTick) {
        return 15728880;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet spriteSet;

        public Provider(SpriteSet spriteSet) {
            this.spriteSet = spriteSet;
        }

        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            return new FlameJetParticle(worldIn, x, y, z, xSpeed, ySpeed, zSpeed, this.spriteSet);
        }
    }
}
