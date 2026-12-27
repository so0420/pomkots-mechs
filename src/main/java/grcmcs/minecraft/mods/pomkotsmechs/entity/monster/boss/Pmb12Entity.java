package grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss;

import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.GenericPomkotsMonster;
import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The main villain, phases 1 and 2. How much of the fight takes place is set per appearance:
 * <ul>
 *   <li>{@link #APPEARANCE_MIDDLE}: middle of the story, phase 1 only</li>
 *   <li>{@link #APPEARANCE_LATE}: later, phase 1 then 2</li>
 *   <li>{@link #APPEARANCE_FINAL}: last battle; when beaten it rises again as {@link Pmb12mk2Entity} (phases 3, 4)</li>
 * </ul>
 */
public class Pmb12Entity extends Pmb12BaseEntity {
    public static final int APPEARANCE_MIDDLE = 1;
    public static final int APPEARANCE_LATE = 2;
    public static final int APPEARANCE_FINAL = 3;

    private static final String NBT_APPEARANCE = PomkotsMechs.nbtName("BossAppearance");

    private int appearance = APPEARANCE_FINAL;

    public Pmb12Entity(EntityType<? extends GenericPomkotsMonster> entityType, Level world) {
        super(entityType, world);
    }

    @Override
    public String getMechName() {
        return "pmb12";
    }

    public void setAppearance(int appearance) {
        this.appearance = Math.clamp(appearance, APPEARANCE_MIDDLE, APPEARANCE_FINAL);
    }

    @Override
    protected int battlePhase(float healthRatio) {
        return appearance == APPEARANCE_MIDDLE || healthRatio > 0.5F ? AI_MODE_BATTLE_PHASE_1 : AI_MODE_BATTLE_PHASE_2;
    }

    @Override
    protected String dashFollowUp() {
        return "claw";
    }

    @Override
    protected void registerAttacks() {
        super.registerAttacks();
        attack("beam", 160, 60, FROM_PHASE_2, 12, -1, 25, false, this::beam);
        chargeAttack(AI_MODE_ALL, 20);
    }

    @Override
    protected void onDeathFinished(ServerLevel level) {
        super.onDeathFinished(level);
        if (appearance == APPEARANCE_FINAL) {
            Pmb12mk2Entity next = new Pmb12mk2Entity(PomkotsMechs.PMB12MK2.get(), level);
            next.snapTo(this.getX(), this.getY(), this.getZ(), this.getYRot(), 0);
            next.setCustomName(this.getCustomName());
            next.setTarget(this.getTarget());
            next.transform();
            level.addFreshEntity(next);
        }
    }

    @Override
    public void addAdditionalSaveData(ValueOutput compound) {
        super.addAdditionalSaveData(compound);
        compound.putInt(NBT_APPEARANCE, appearance);
    }

    @Override
    public void readAdditionalSaveData(ValueInput compound) {
        super.readAdditionalSaveData(compound);
        setAppearance(compound.getIntOr(NBT_APPEARANCE, APPEARANCE_FINAL));
    }
}
