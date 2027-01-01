package grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;

/** Client side: sounds and sparks of the workbench jobs. The bots themselves are drawn by MechMaintenanceRenderer. */
final class MechMaintenanceEffects {
    private static final String REPAIR_LOOP = "maintenance_repair";
    private static final String SUPPLY_LOOP = "maintenance_supply";

    private final Pmvc01Entity mech;
    private boolean repairing;
    private boolean supplying;
    private int lastRepairTick;
    /** Crates whose clunk was played, or -1 when no supply job was running on the last tick. */
    private int loadSounds = -1;

    MechMaintenanceEffects(Pmvc01Entity mech) {
        this.mech = mech;
    }

    void tick() {
        int repair = (int) mech.getJobElapsed(mech.getRepairEndTime(), 0);
        int supply = (int) mech.getJobElapsed(mech.getSupplyEndTime(), 0);

        // the bots need a moment to get to the mech
        boolean weld = repair >= 20 && repair < MechMaintenance.JOB_TICKS - 20;
        if (weld) {
            mech.startWeaponLoopSound(REPAIR_LOOP, PomkotsMechs.SE_REPAIR_WELD.get());
            spawnWeldSparks();
        } else if (repairing) {
            mech.stopWeaponLoopSound(REPAIR_LOOP);
        }
        repairing = weld;
        if (repair < 0 && lastRepairTick >= MechMaintenance.JOB_TICKS - 10) {
            mech.healEffectClient(mech.level(), mech);
        }
        lastRepairTick = repair;

        boolean supplyRunning = supply >= 0 && supply < MechMaintenance.JOB_TICKS;
        if (supplyRunning) {
            mech.startWeaponLoopSound(SUPPLY_LOOP, PomkotsMechs.SE_SUPPLY_HOVER.get());
            // the clunk of the crate is a quarter of a second into the sound
            int loads = MechMaintenance.loadsDue(supply + 6);
            // counted, because the client's game time jumps when the server corrects it
            if (loadSounds >= 0 && loads > loadSounds) mech.playSoundPublic(PomkotsMechs.SE_SUPPLY_LOAD.get());
            loadSounds = Math.max(loadSounds, loads);
        } else {
            if (supplying) mech.stopWeaponLoopSound(SUPPLY_LOOP);
            loadSounds = -1;
        }
        supplying = supplyRunning;
    }

    private void spawnWeldSparks() {
        RandomSource random = mech.level().getRandom();
        for (int i = 0; i < 2; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double radius = mech.getBbWidth() * (0.25 + 0.25 * random.nextDouble());
            mech.level().addParticle(ParticleTypes.ELECTRIC_SPARK,
                    mech.getX() + Math.cos(angle) * radius,
                    mech.getY() + 0.5 + random.nextDouble() * mech.getBbHeight(),
                    mech.getZ() + Math.sin(angle) * radius,
                    random.nextGaussian() * 0.6, random.nextDouble() * 0.5, random.nextGaussian() * 0.6);
        }
    }
}
