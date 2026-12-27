package grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss;

import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.GenericPomkotsMonster;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.MineEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Winged missile carrier: swarms from the wings, vertical launches, mines and a shoulder cannon. */
public class Pmb11Entity extends HumanoidBossEntity {
    public Pmb11Entity(EntityType<? extends GenericPomkotsMonster> entityType, Level world) {
        super(entityType, world);
    }

    @Override
    public String getMechName() {
        return "pmb11";
    }

    @Override
    protected String dashFollowUp() {
        return "punch";
    }

    @Override
    protected void registerAttacks() {
        attack("swarm", 80, 42, AI_MODE_ALL, 15, -1, 25, false, this::swarm);
        attack("cannon", 80, 50, AI_MODE_ALL, 15, -1, 20, true, this::cannon);
        attack("vertical", 120, 40, FROM_PHASE_2, 10, -1, 20, false, this::vertical);
        attack("mines", 160, 34, FROM_PHASE_2, 0, 50, 15, false, this::mines);
        attack("punch", 40, 28, AI_MODE_ALL, 0, 18, 30, false, this::punch);
        chargeAttack(FROM_PHASE_3, 15);
    }

    private void swarm(int tick, LivingEntity target) {
        if (tick >= 13 && tick <= 28 && (tick - 13) % 3 == 0) {
            int volley = (tick - 13) / 3;
            for (int side = -1; side <= 1; side += 2) {
                missile(target, new Vec3(side * (4.9 + volley % 3 * 0.7), 11.2 + volley % 2, 1.4),
                        -10F - volley * 3, -side * (20F + volley * 7), 4F);
            }
        }
    }

    private void cannon(int tick, LivingEntity target) {
        if (tick == 17 || tick == 24 || tick == 31) {
            grenade(target, new Vec3(3.5, 12.9, 5), getMechData().grenadeDamage, 5, 0F);
        }
    }

    private void vertical(int tick, LivingEntity target) {
        if (tick >= 13 && tick <= 25 && (tick - 13) % 4 == 0) {
            for (int i = 0; i < 3; i++) {
                missile(target, new Vec3(-2.2 - i * 0.6, 12.8, 0.4), -80F, (i - 1) * 40F, 7F);
            }
        }
    }

    private void mines(int tick, LivingEntity target) {
        if (tick == 17) {
            for (int i = 0; i < 8; i++) {
                double angle = Math.PI / 4 * i + random.nextDouble() * 0.4;
                double distance = 12 + random.nextDouble() * 18;
                MineEntity mine = new MineEntity(PomkotsMechs.MINE.get(), this.level(), this);
                mine.setPos(local(i % 2 == 0 ? 3.3 : -3.3, 4, 2.4));
                mine.setNoGravity(false);
                mine.setExplosionScale(getMechData().grenadeExplosionScale);
                mine.setDeltaMovement(Math.cos(angle) * distance / 18, 0.55, Math.sin(angle) * distance / 18);
                this.level().addFreshEntity(mine);
            }
        }
    }

    private void punch(int tick, LivingEntity target) {
        if (tick == 9 || tick == 17) {
            strike(8, 12, 0.6F, 5, 1);
        }
    }
}
