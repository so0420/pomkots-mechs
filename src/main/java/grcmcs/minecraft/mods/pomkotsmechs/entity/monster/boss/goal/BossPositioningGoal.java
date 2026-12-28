package grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.goal;

import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.BaseBossEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Keeps the boss inside the distance band its weapons want: straight in when too far, straight back when too close.
 * Inside the band it holds its ground and now and then takes one short side step instead of circling the target.
 */
public class BossPositioningGoal extends SimpleBossWalkGoal {
    private enum Plan { APPROACH, RETREAT, SIDE_STEP, HOLD }

    private final double near;
    private final double far;
    private Plan plan = Plan.HOLD;
    private Vec3 sideStep = Vec3.ZERO;
    private int side = 1;

    public BossPositioningGoal(BaseBossEntity mob, double speed, double near, double far) {
        super(mob, speed, far);
        this.near = near;
        this.far = far;
    }

    @Override
    public void start() {
        super.start();
        if (target == null) {
            return;
        }
        Vec3 toTarget = target.position().subtract(mob.position()).multiply(1, 0, 1);
        double distance = toTarget.length();
        if (distance > far) {
            plan = Plan.APPROACH;
            ticksRemaining = 25;
        } else if (distance < near) {
            plan = Plan.RETREAT;
            ticksRemaining = 20;
        } else if (mob.getRandom().nextInt(3) == 0 && distance > 0.1) {
            plan = Plan.SIDE_STEP;
            ticksRemaining = 14;
            side = -side;           // one step out, the next one back
            sideStep = new Vec3(-toTarget.z, 0, toTarget.x).scale(side * moveSpeed / distance);
        } else {
            plan = Plan.HOLD;
            ticksRemaining = 8;
        }
    }

    @Override
    protected Vec3 calculateHorizontalDirection(Vec3 toTarget) {
        Vec3 flat = new Vec3(toTarget.x, 0, toTarget.z);
        double distance = flat.length();
        boolean arrived = switch (plan) {
            case APPROACH -> distance <= Math.max(near, far - 3);
            case RETREAT -> distance >= Math.min(far, near + 4) || distance < 0.1;
            default -> false;
        };
        if (arrived) {
            ticksRemaining = 0;
            return Vec3.ZERO;
        }
        return switch (plan) {
            case APPROACH -> flat.scale(moveSpeed / distance);
            case RETREAT -> flat.scale(-moveSpeed / distance);
            case SIDE_STEP -> sideStep;
            case HOLD -> Vec3.ZERO;
        };
    }
}
