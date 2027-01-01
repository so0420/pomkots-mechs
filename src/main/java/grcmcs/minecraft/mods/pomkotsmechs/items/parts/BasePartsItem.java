package grcmcs.minecraft.mods.pomkotsmechs.items.parts;

import grcmcs.minecraft.mods.pomkotsmechs.PomkotsMechs;
import grcmcs.minecraft.mods.pomkotsmechs.entity.npc.pilot.ai.WeaponAIProfile;
import grcmcs.minecraft.mods.pomkotsmechs.entity.projectile.custom.PomkotsCustomThrowableProjectile;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.custom.Pmvc01Entity;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.equipment.action.custom.ActionWeapon;
import grcmcs.minecraft.mods.pomkotsmechs.entity.vehicle.equipment.action.custom.Motion;
import grcmcs.minecraft.mods.pomkotsmechs.config.datapack.PomkotsDataPack;
import grcmcs.minecraft.mods.pomkotsmechs.config.datapack.PomkotsDataPackManager;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.extension.SBUnitProtoTypeItem;
import grcmcs.minecraft.mods.pomkotsmechs.util.Utils;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.nbt.CompoundTag;
import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.renderer.GeoItemRenderer;
import grcmcs.minecraft.mods.pomkotsmechs.port.ItemNbt;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.world.phys.Vec3;

import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

public abstract class BasePartsItem extends Item implements GeoItem {
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public BasePartsItem(Properties properties) {
        super(properties);
    }

    // PORT-NOTE(26.3): GeckoLib 5 wiring; the Architectury/Forge render-provider hooks (makeRenderer, regForForge) are gone.
    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        consumer.accept(new GeoRenderProvider() {
            private GeoItemRenderer<?> renderer;

            @Override
            public GeoItemRenderer<?> getGeoItemRenderer() {
                if (this.renderer == null)
                    this.renderer = (GeoItemRenderer<?>)newRenderer();

                return this.renderer;
            }
        });
    }

    public abstract Object newRenderer();

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    private CachedBoneFinder parentBoneFinder = null;

    public void setCachedBoneFinder(CachedBoneFinder b) {
        parentBoneFinder = b;
    }

    public CachedBoneFinder getCachedBoneFinder() {
        return parentBoneFinder;
    }

    private Pmvc01Entity parentEntity = null;

    public void setParentEntity(Pmvc01Entity b) {
        parentEntity = b;
    }

    public Pmvc01Entity getParentEntity() {
        return parentEntity;
    }

    public enum AttachSide {
        RIGHT("right"),
        LEFT("left");

        private final String text;
        private AttachSide(final String text) {
            this.text = text;
        }

        public String getString() {
            return this.text;
        }
    };

    private AttachSide attachSide = AttachSide.RIGHT;

    public AttachSide getSide() {
        return attachSide;
    }

    public void setSide(AttachSide s) {
        attachSide = s;
    }

    public abstract String getPartsSeriesName();

    public enum PartsCategory {
        HEAD("head"),
        BODY("body"),
        ARM("arm"),
        LEGS("legs"),
        GENERATOR("generator"),
        BOOSTER("booster"),
        EXTENSION("extension"),
        FUEL("fuel"),
        MAGAZINE("magazine"),
        WEAPON("weapon");

        private final String text;
        private PartsCategory(final String text) {
            this.text = text;
        }

        public String getString() {
            return this.text;
        }
    };

    public abstract PartsCategory getPartsCategory();

    public enum WeaponCategory {
        RIFLE("rifle"),
        MACHINE_GUN("machine_gun"),
        SHOT_GUN("shot_gun"),
        GRENADE("grenade"),
        MELEE("melee"),
        MISSILE("missile"),
        MISC("misc"),
        NONE("none");

        private final String text;
        private WeaponCategory(final String text) {
            this.text = text;
        }

        public String getString() {
            return this.text;
        }
    };

    public abstract WeaponCategory getWeaponCategory();

    private static final String LEVEL_KEY = PomkotsMechs.nbtName("Level");
    /** Key of parts made by old versions; read in compatibility mode only, never written. */
    private static final String LEGACY_LEVEL_KEY = "Level";

    /** Level of the stack, always within 1..{@link #getMaxLevel()}. Parts without a stored level get the maximum. */
    public int getLevel(ItemStack stack) {
        CompoundTag tag = ItemNbt.view(stack);
        int maxLevel = getMaxLevel();
        if (tag != null) {
            // LEVEL_KEY first: upgrading an old part writes it and leaves the old key as it was
            if (tag.contains(LEVEL_KEY)) {
                return Mth.clamp(tag.getIntOr(LEVEL_KEY, 1), 1, maxLevel);
            }
            if (PomkotsMechs.CONFIG.enablePartsLevelCompatibility && tag.contains(LEGACY_LEVEL_KEY)) {
                return Mth.clamp(tag.getIntOr(LEGACY_LEVEL_KEY, 1), 1, maxLevel);
            }
        }

        setLevel(stack, maxLevel);
        return maxLevel;
    }

    public void setLevel(ItemStack stack, int level) {
        if (PomkotsMechs.CONFIG.enablePartsLevelCompatibility) {
            ItemNbt.edit(stack, tag -> tag.putInt(LEVEL_KEY, level));

        } else {
            var tag = ItemNbt.get(stack);
            tag.putInt(LEVEL_KEY, level);
            ItemNbt.set(stack, tag);

        }
    }

    @Override
    public void onCraftedBy(ItemStack stack, Player player) {
        setLevel(stack, 1);
    }

    public int getMaxLevel() {
        var data = getPartsData();
        if (data == null || data.levels == null || data.levels.isEmpty()) {
            return 1;
        } else {
            return data.levels.size();
        }
    }

    private PomkotsDataPack.PartsData getPartsData() {
        if (this instanceof BasePartsItem.Head || this instanceof BasePartsItem.Body || this instanceof BasePartsItem.Arm || this instanceof BasePartsItem.Legs) {
            return PomkotsDataPackManager.getInstance().getDataPack().getPartsData(getPartsSeriesName() + getPartsCategory().getString());
        } else {
            return PomkotsDataPackManager.getInstance().getDataPack().getPartsData(getPartsSeriesName());
        }
    }

    private PomkotsDataPack.LevelData getLevelData(ItemStack stack, PomkotsDataPack.PartsData data) {
        if (data != null && data.levels != null && !data.levels.isEmpty()) {
            int level = getLevel(stack);
            return data.levels.get(level - 1);
        } else {
            return new PomkotsDataPack.LevelData();
        }
    }

    /** All level dependent values of this stack at once. Read only: the object is shared by every stack of that level. */
    public PomkotsDataPack.LevelData getLevelData(ItemStack stack) {
        return getLevelData(stack, getPartsData());
    }

    public String getAdditionalDescription(ItemStack stack) {
        var data = getPartsData();
        return (data != null) ? data.description : "";

    }

    public int getWeight(ItemStack stack) {
        var data = getPartsData();
        return (data != null) ? data.weight : 0;
    }

    public int getDurability(ItemStack stack) {
        var data = getLevelData(stack);
        return data.durability;
    }

    public int getMaxWeight(ItemStack stack) {
        var data = getLevelData(stack);
        return data.maxWeight;
    }

    public float getSpeedModifier(ItemStack stack) {
        var data = getLevelData(stack);
        return data.speedModifier;
    }

    public float getJumpModifier(ItemStack stack) {
        var data = getLevelData(stack);
        return data.jumpModifier;
    }

    public float getDamage(ItemStack stack) {
        var data = getLevelData(stack);
        return data.damage;
    }

    public int getMissileMaxNum(ItemStack stack) {
        var data = getLevelData(stack);
        return data.missileMaxNum;
    }

    public float getMissileLockInterval(ItemStack stack) {
        var data = getLevelData(stack);
        return data.missileLockInterval;
    }

    public int getMaxEnergy(ItemStack stack) {
        var data = getLevelData(stack);
        return data.maxEnergy;
    }

    public float getEnergyChargePerTick(ItemStack stack) {
        var data = getLevelData(stack);
        return data.energyChargePerTick;
    }

    public int getWorkSecPerFuel(ItemStack stack) {
        var data = getLevelData(stack);
        return data.workSecPerFuel;
    }

    public int getEnergyConsumeEvasion(ItemStack stack) {
        var data = getLevelData(stack);
        return data.energyConsumeEvasion;
    }

    public int getEnergyConsumeVertical(ItemStack stack) {
        var data = getLevelData(stack);
        return data.energyConsumeVertical;
    }

    public float getSpeedModifierEvasion(ItemStack stack) {
        var data = getLevelData(stack);
        return data.speedModifierEvasion;
    }

    public float getSpeedModifierVertical(ItemStack stack) {
        var data = getLevelData(stack);
        return data.speedModifierVertical;
    }

    public int getBulletsPerMagazine(ItemStack stack) {
        var data = getLevelData(stack);
        return data.bulletsPerMagazine;
    }

    public int getEnergyConsumePerTick(ItemStack stack) {
        var data = getLevelData(stack);
        return data.energyConsumePerTick;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);

        // ツールチップに情報を追加
        tooltip.accept(Component.literal(getAdditionalDescription(stack)).withStyle(ChatFormatting.BLUE));
        tooltip.accept(Component.literal(getLocalizedString("{text.pomkotsmechs.gui.partsintro.level}") + ": " + getLevel(stack)).withStyle(ChatFormatting.WHITE));
        tooltip.accept(Component.literal(getLocalizedString("{text.pomkotsmechs.gui.partsintro.weight}") + ": " + String.format("%d", getWeight(stack))).withStyle(ChatFormatting.WHITE));

        if (this instanceof Weapon) {
            tooltip.accept(Component.literal(getLocalizedString("{text.pomkotsmechs.gui.partsintro.attack}") + ": " + String.format("%.1f", getDamage(stack))).withStyle(ChatFormatting.WHITE));

            if (WeaponCategory.MISSILE == getWeaponCategory()) {
                tooltip.accept(Component.literal(getLocalizedString("{text.pomkotsmechs.gui.partsintro.maxmissilenum}") + ": " + String.format("%d", getMissileMaxNum(stack))).withStyle(ChatFormatting.WHITE));
                tooltip.accept(Component.literal(getLocalizedString("{text.pomkotsmechs.gui.partsintro.lockinterval}") + ": " + String.format("%.1f", getMissileLockInterval(stack))).withStyle(ChatFormatting.WHITE));
            }
        } else if (this instanceof Generator) {
            tooltip.accept(Component.literal(getLocalizedString("{text.pomkotsmechs.gui.partsintro.maxenergy}") + ": " + String.format("%d", getMaxEnergy(stack))).withStyle(ChatFormatting.WHITE));
            tooltip.accept(Component.literal(getLocalizedString("{text.pomkotsmechs.gui.partsintro.enchargepertick}") + ": " + String.format("%.1f", getEnergyChargePerTick(stack))).withStyle(ChatFormatting.WHITE));
            tooltip.accept(Component.literal(getLocalizedString("{text.pomkotsmechs.gui.partsintro.worksecperfuel}") + ": " + String.format("%d", getWorkSecPerFuel(stack))).withStyle(ChatFormatting.WHITE));

        } else if (this instanceof Booster) {
            tooltip.accept(Component.literal(getLocalizedString("{text.pomkotsmechs.gui.partsintro.speedmodevasion}") + ": " + String.format("%.1f", getSpeedModifierEvasion(stack))).withStyle(ChatFormatting.WHITE));
            tooltip.accept(Component.literal(getLocalizedString("{text.pomkotsmechs.gui.partsintro.speedmodvertical}") + ": " + String.format("%.1f", getSpeedModifierVertical(stack))).withStyle(ChatFormatting.WHITE));

            tooltip.accept(Component.literal(getLocalizedString("{text.pomkotsmechs.gui.partsintro.enconsumeevasion}") + ": " + String.format("%d", getEnergyConsumeEvasion(stack))).withStyle(ChatFormatting.WHITE));
            tooltip.accept(Component.literal(getLocalizedString("{text.pomkotsmechs.gui.partsintro.enconsumevertical}") + ": " + String.format("%d", getEnergyConsumeVertical(stack))).withStyle(ChatFormatting.WHITE));

        } else if (this instanceof SBUnitProtoTypeItem) {
            tooltip.accept(Component.literal(getLocalizedString("{text.pomkotsmechs.gui.partsintro.enconsumepertick}") + ": " + String.format("%d", getEnergyConsumePerTick(stack))).withStyle(ChatFormatting.WHITE));

        } else if (this instanceof MechParts){
            tooltip.accept(Component.literal(getLocalizedString("{text.pomkotsmechs.gui.partsintro.durability}") + ": " + String.format("%d", getDurability(stack))).withStyle(ChatFormatting.WHITE));
            if (PartsCategory.LEGS == getPartsCategory()) {
                tooltip.accept(Component.literal(getLocalizedString("{text.pomkotsmechs.gui.partsintro.maxweight}") + ": " + String.format("%d", getMaxWeight(stack))).withStyle(ChatFormatting.WHITE));
                tooltip.accept(Component.literal(getLocalizedString("{text.pomkotsmechs.gui.partsintro.speed}") + ": " + String.format("%.1f", getSpeedModifier(stack))).withStyle(ChatFormatting.WHITE));
                tooltip.accept(Component.literal(getLocalizedString("{text.pomkotsmechs.gui.partsintro.jumpspeed}") + ": " + String.format("%.1f", getJumpModifier(stack))).withStyle(ChatFormatting.WHITE));
            }
        }
    }

    private String getLocalizedString(String id) {
        return Utils.string2Component(id).getString();
    }

    public String getDefaultColor() {
        return "gray";
    }

    public static abstract class MechParts extends BasePartsItem {
        public MechParts(Properties properties) {
            super(properties);
        }
    }

    public static abstract class Head extends MechParts {
        public Head(Properties properties) {
            super(properties);
        }

        public PartsCategory getPartsCategory() {
            return PartsCategory.HEAD;
        }
        public WeaponCategory getWeaponCategory() {return WeaponCategory.NONE;}
        public boolean isFullCovered() {
            return false;
        }
    }

    public static abstract class Body extends MechParts {
        public Body(Properties properties) {
            super(properties);
        }

        public PartsCategory getPartsCategory() {
            return PartsCategory.BODY;
        }
        public WeaponCategory getWeaponCategory() {return WeaponCategory.NONE;}

        public float getNeckPos() {
            return 0F;
        }

        /** Offset of the head on this torso, in model pixels. Unlike the neck position it follows the torso's pose. */
        public Vec3 getHeadOffset() {
            return Vec3.ZERO;
        }
    }

    public static abstract class Arm extends MechParts {
        public Arm(Properties properties) {
            super(properties);
        }

        public PartsCategory getPartsCategory() {
            return PartsCategory.ARM;
        }
        public WeaponCategory getWeaponCategory() {return WeaponCategory.NONE;}
    }

    public static abstract class Legs extends MechParts {
        public Legs(Properties properties) {
            super(properties);
        }

        public PartsCategory getPartsCategory() {
            return PartsCategory.LEGS;
        }
        public WeaponCategory getWeaponCategory() {return WeaponCategory.NONE;}
    }

    public static abstract class Generator extends MechParts {
        public Generator(Properties properties) {
            super(properties);
        }

        public PartsCategory getPartsCategory() {
            return PartsCategory.GENERATOR;
        }
        public WeaponCategory getWeaponCategory() {return WeaponCategory.NONE;}
    }

    public static abstract class Booster extends MechParts {
        public Booster(Properties properties) {
            super(properties);
        }

        public PartsCategory getPartsCategory() {
            return PartsCategory.BOOSTER;
        }
        public WeaponCategory getWeaponCategory() {return WeaponCategory.NONE;}
    }

    public static abstract class Extension extends BasePartsItem {
        public Extension(Properties properties) {
            super(properties);
        }

        public PartsCategory getPartsCategory() {
            return PartsCategory.EXTENSION;
        }
        public WeaponCategory getWeaponCategory() {return WeaponCategory.NONE;}
    }

    public static abstract class Magazine extends BasePartsItem {
        public Magazine(Properties properties) {
            super(properties);
        }

        public PartsCategory getPartsCategory() {
            return PartsCategory.MAGAZINE;
        }
        public WeaponCategory getWeaponCategory() {return WeaponCategory.NONE;}
    }

    public static abstract class Fuel extends BasePartsItem {
        public Fuel(Properties properties) {
            super(properties);
        }

        public PartsCategory getPartsCategory() {
            return PartsCategory.FUEL;
        }
        public WeaponCategory getWeaponCategory() {return WeaponCategory.NONE;}
    }

    public static interface WeaponInterface {
        /** Local render offset in Blockbench pixels and rotation in degrees. */
        record FlightRenderTransform(double offsetX, double offsetY, double offsetZ,
                                     float rotationX, float rotationY, float rotationZ) {
            public static final FlightRenderTransform IDENTITY =
                    new FlightRenderTransform(0.0D, 0.0D, 0.0D, 0.0F, 0.0F, 0.0F);
        }

        record ShoulderStowTransform(
                double offsetX,
                double offsetY,
                double offsetZ,
                float rotationX,
                float rotationY,
                float rotationZ
        ) {
            public static final ShoulderStowTransform DEFAULT =
                    new ShoulderStowTransform(0.0D, 0.0D, 10.0D, 0.0F, 0.0F, 0.0F);
        }

        public enum WeaponAttachPoint {
            ATTACH_POINT_HAND("hand"),
            ATTACH_POINT_ARM("arm"),
            ATTACH_POINT_SHOULDER("shoulder"),
            ATTACH_POINT_ALL("all");

            private final String text;
            private WeaponAttachPoint(final String text) {
                this.text = text;
            }

            public String getString() {
                return this.text;
            }
        };

//        public static final String ATTACH_POINT_HAND = "hand";
//        public static final String ATTACH_POINT_ARM = "arm";
//        public static final String ATTACH_POINT_SHOULDER = "shoulder";

        public void tickWeaponInAction(ActionWeapon.WeaponMechInterface context, int tick, boolean isOnFire);
        public WeaponAttachPoint getWeaponAttachPoint();
        public Motion getMotion();
        public int getCoolTime();
        public int maxMultiLockNum();
        public boolean isSoftLockEnabled();
        default public void startUsing(ActionWeapon.WeaponMechInterface context) {
        }
        default public void endUsing(ActionWeapon.WeaponMechInterface context) {
        }
        default public boolean isMatchAmmo(Magazine mag) {
            return false;
        }
        default public boolean isToggleOn(ActionWeapon.WeaponMechInterface context) {
            return false;
        }

        /** Rounds this weapon gets out of a magazine that nominally holds the given number. */
        default int adjustMagazineCapacity(int bulletsPerMagazine) {
            return bulletsPerMagazine;
        }

        /** Edge of a melee weapon in its model (Blockbench pixels): the blow leaves a sheet of light between the two points. */
        record MeleeTrail(Vec3 base, Vec3 tip) {}

        default @Nullable MeleeTrail getMeleeTrail() {
            return null;
        }

        /** Opt-in for procedural pitch posing of shoulder-mounted weapons. */
        default boolean usesShoulderPitchAiming() {
            return false;
        }

        /** Opt-in for procedural pitch posing of arm/hand-mounted weapons. */
        default boolean usesArmPitchAiming() {
            return false;
        }

        /** Whether this weapon can be started while the mech is in FLIGHT mode. */
        default boolean canUseInFlight() {
            return true;
        }

        /** Applied only to this weapon's rendering in FLIGHT mode. */
        default FlightRenderTransform getFlightRenderTransform(AttachSide side) {
            return FlightRenderTransform.IDENTITY;
        }

        /** Whether firing plays the mech's weapon motion in FLIGHT mode. */
        default boolean useMechMotionInFlight() {
            return true;
        }

        /** Whether firing plays the weapon item's own motion in FLIGHT mode. */
        default boolean useWeaponMotionInFlight() {
            return true;
        }

        /**
         * Additional transform used only while an arm weapon is physically on the shoulder rack.
         * Offsets use Blockbench pixels and rotations use degrees.
         */
        default ShoulderStowTransform getShoulderStowTransform(AttachSide side) {
            return ShoulderStowTransform.DEFAULT;
        }
    }

    public static abstract class Weapon extends BasePartsItem implements WeaponInterface {

        public Weapon(Properties properties) {
            super(properties);
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        }

        public int maxMultiLockNum() {
            return 0;
        }

        public boolean isSoftLockEnabled() {
            return false;
        }

        /** AI pilots: lets a weapon that does not fit its category's fire pattern replace the category profile. */
        public WeaponAIProfile adjustAIProfile(WeaponAIProfile categoryProfile) {
            return categoryProfile;
        }

        public void tickWeaponInAction(ActionWeapon.WeaponMechInterface context, int tick, boolean isOnFire) {
            //NOP
        }

        public PomkotsCustomThrowableProjectile.RangeCategory getCurrentRange(int distance) {
            return PomkotsCustomThrowableProjectile.RangeCategory.OPTIMAL;
        }

        public PartsCategory getPartsCategory() {
            return PartsCategory.WEAPON;
        }

        @Override
        public boolean canUseInFlight() {
            return getWeaponCategory() != WeaponCategory.MELEE;
        }
    }

    public static abstract class WeaponArm extends Weapon {
        public WeaponArm(Properties properties) {
            super(properties);
        }

        @Override
        public boolean isSoftLockEnabled() {
            return true;
        }
    }

    public static abstract class WeaponShoulder extends Weapon {
        public WeaponShoulder(Properties properties) {
            super(properties);
        }
        
        @Override
        public boolean isSoftLockEnabled() {
            return false;
        }
    }
}
