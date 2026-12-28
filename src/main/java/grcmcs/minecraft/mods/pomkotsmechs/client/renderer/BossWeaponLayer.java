package grcmcs.minecraft.mods.pomkotsmechs.client.renderer;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.PerBoneRender;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.geckolib.util.RenderUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import grcmcs.minecraft.mods.pomkotsmechs.entity.monster.boss.HumanoidBossEntity;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.BasePartsItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.KintokiItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.MitakeItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.Pmb09CannonItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.Pmb10MissileItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.Pmb11WingItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.Pmb12mk2TentacleItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.SuwaItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.weapons.TenpouItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/** Draws the mech weapons mounted on a walking boss, enlarged from mech to boss size. */
public class BossWeaponLayer<T extends HumanoidBossEntity> extends GeoRenderLayer<T, Void, LivingEntityRenderState> {
    private static final DataTicket<Weapons> WEAPONS = DataTicket.create("pomkotsmechs_boss_weapons", Weapons.class);
    private static final float SCALE = 1.7F;

    /** What the machine carries on that shoulder by itself. */
    private static final Map<String, List<List<String>>> SHOULDER_GEAR = Map.of(
            "pmb09", List.of(List.of("right_cannon1", "right_cannon2"), List.of("left_cannon1", "left_cannon2")),
            "pmb10", List.of(List.of("rifle_mount"), List.of("missile_rack")),
            "pmb11", List.of(List.of("container"), List.of("back_mast", "back_arm")));

    /** Slots: right hand, left hand, right shoulder, left shoulder. */
    private record Weapons(@Nullable ItemStackRenderState[] items, boolean[] flipped, float[] pitch, List<String> hiddenBones) {
    }

    /**
     * Turns a shoulder weapon's muzzle forward. Most are modelled hanging down; the others come level on a mech through
     * the 20 degree tilt of its mount or the folded pose of the weapon itself.
     */
    private static float shoulderPitch(BasePartsItem.Weapon weapon) {
        if (weapon instanceof Pmb09CannonItem) {
            return -90;
        } else if (weapon instanceof SuwaItem) {
            return -35;
        } else if (weapon instanceof Pmb10MissileItem || weapon instanceof Pmb11WingItem || weapon instanceof Pmb12mk2TentacleItem) {
            return -20;
        } else if (weapon instanceof KintokiItem || weapon instanceof MitakeItem) {
            return 0;
        }
        return 90;
    }

    public BossWeaponLayer(GeoRenderer<T, Void, LivingEntityRenderState> renderer) {
        super(renderer);
    }

    public static List<String> hiddenBones(RenderPassInfo<LivingEntityRenderState> info) {
        Weapons weapons = info.getGeckolibData(WEAPONS);
        return weapons == null ? List.of() : weapons.hiddenBones();
    }

    @Override
    public void addRenderData(T boss, @Nullable Void relatedObject, LivingEntityRenderState renderState, float partialTick) {
        ItemStackRenderState[] items = new ItemStackRenderState[4];
        boolean[] flipped = new boolean[4];
        float[] pitch = new float[4];
        List<String> hidden = new ArrayList<>();
        for (int slot = 0; slot < 4; slot++) {
            ItemStack stack = boss.getWeapon(slot);
            if (!(stack.getItem() instanceof BasePartsItem.Weapon weapon)) {
                continue;
            }
            weapon.setSide(slot % 2 == 0 ? BasePartsItem.AttachSide.RIGHT : BasePartsItem.AttachSide.LEFT);
            items[slot] = RenderUtil.createRenderStateForItem(stack, Minecraft.getInstance().getItemModelResolver(),
                    ItemDisplayContext.NONE, boss);
            weapon.setSide(null);
            pitch[slot] = shoulderPitch(weapon);
            flipped[slot] = slot == 0 && weapon instanceof TenpouItem;
            List<List<String>> gear = SHOULDER_GEAR.get(boss.getMechName());
            if (slot == 0 && "pmb13".equals(boss.getMechName())) {
                hidden.add("rifle");         // what it holds by itself
            } else if (slot >= 2 && gear != null) {
                hidden.addAll(gear.get(slot - 2));
            }
        }
        renderState.addGeckolibData(WEAPONS, new Weapons(items, flipped, pitch, hidden));
    }

    @Override
    public void addPerBoneRender(RenderPassInfo<LivingEntityRenderState> info,
                                 BiConsumer<GeoBone, PerBoneRender<LivingEntityRenderState>> consumer) {
        Weapons weapons = info.getGeckolibData(WEAPONS);
        if (weapons == null) {
            return;
        }
        for (int slot = 0; slot < 4; slot++) {
            if (weapons.items()[slot] == null) {
                continue;
            }
            String side = slot % 2 == 0 ? "right" : "left";
            GeoBone bone = slot >= 2 ? info.model().getBone(side + "_shoulder").orElse(null)
                    : info.model().getBone(side + "_hand").or(() -> info.model().getBone(side + "_lower_arm")).orElse(null);
            if (bone != null) {
                int index = slot;
                boolean noHand = slot < 2 && bone.name().endsWith("_lower_arm");
                consumer.accept(bone, (pass, b, tasks) -> {
                    PoseStack pose = pass.poseStack();
                    pose.pushPose();
                    if (index >= 2) {               // on top of the shoulder, muzzle forward
                        pose.translate(index == 2 ? 0.6F : -0.6F, 1.5F, 0.4F);
                        pose.rotateDegrees(Axis.XP, weapons.pitch()[index]);
                    } else if (noHand) {            // PMB09 has gun arms: under the barrel
                        pose.translate(0, -1.5F, 0);
                    }
                    if (weapons.flipped()[index]) {
                        pose.rotateDegrees(Axis.YP, 180);
                    }
                    pose.scale(SCALE, SCALE, SCALE);
                    weapons.items()[index].submit(pose, tasks, pass.packedLight(), OverlayTexture.NO_OVERLAY, 0);
                    pose.popPose();
                });
            }
        }
    }
}
