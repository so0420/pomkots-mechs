package grcmcs.minecraft.mods.pomkotsmechs.client.renderer.parts;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoItemRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.Bones;
import grcmcs.minecraft.mods.pomkotsmechs.client.geo.JetFold;
import grcmcs.minecraft.mods.pomkotsmechs.client.model.parts.BasePartsItemModel;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.BasePartsItem;
import grcmcs.minecraft.mods.pomkotsmechs.items.parts.CachedBoneFinder;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * PORT-NOTE(26.3): GeckoLib 5 bones are immutable/shared and animated values are per-pass BoneSnapshots.
 * The 4.x direct GeoBone copy from the mech is split in two:
 * 1) the mech renderer calls {@link #captureMechBones} from a BoneUpdater, which stores the mech's values in its CachedBoneFinder;
 * 2) this renderer captures the CachedBoneFinder (static item context, as in 4.x) during extraction and copies the
 *    stored values into its own snapshots in adjustModelBonesForRender.
 */
public class BasePartsItemRenderer<T extends BasePartsItem> extends GeoItemRenderer<T> {
    public static final DataTicket<CachedBoneFinder> BONE_FINDER = DataTicket.create("pomkotsmechs_parts_bone_finder", CachedBoneFinder.class);
    /** How far an arms or legs part is from its place, see {@link CachedBoneFinder#setLimbsAway}. */
    public static final DataTicket<Float> LIMBS_AWAY = DataTicket.create("pomkotsmechs_parts_limbs_away", Float.class);
    public static final DataTicket<Float> NECK_POS = DataTicket.create("pomkotsmechs_parts_neck_pos", Float.class);
    public static final DataTicket<Vec3> HEAD_OFFSET = DataTicket.create("pomkotsmechs_parts_head_offset", Vec3.class);
    public static final DataTicket<Boolean> SHOW_LID = DataTicket.create("pomkotsmechs_parts_show_lid", Boolean.class);

    /** All mech bones any part copies. */
    private static final List<String> MECH_BONES = List.of(
            "root", "roll", "hips", "spine", "body", "body_rot",
            "right_shoulder", "right_upper_arm", "right_lower_arm",
            "left_shoulder", "left_upper_arm", "left_lower_arm",
            "right_upper_leg", "right_lower_leg", "right_foot",
            "left_upper_leg", "left_lower_leg", "left_foot");

    public BasePartsItemRenderer(BasePartsItemModel model) {
        super(model);
    }

    /** Stores the mech's current bone values for the parts; call from a BoneUpdater of the mech's render pass. */
    public static void captureMechBones(CachedBoneFinder finder, BoneSnapshots mechSnapshots) {
        for (String name : MECH_BONES) {
            mechSnapshots.get(name).ifPresent(m -> finder.setBoneValues(name,
                    m.getTranslateX(), m.getTranslateY(), m.getTranslateZ(),
                    Bones.getRotX(m), Bones.getRotY(m), Bones.getRotZ(m)));
        }
    }

    @Override
    public void addRenderData(T animatable, @Nullable RenderData renderData, GeoRenderState renderState, float partialTick) {
        super.addRenderData(animatable, renderData, renderState, partialTick);
        var finder = animatable.getCachedBoneFinder();
        if (finder != null) {
            renderState.addGeckolibData(BONE_FINDER, finder);
            // the model is posed long after the finder went on to the next part
            renderState.addGeckolibData(LIMBS_AWAY, finder.getLimbsAway());
        }
    }

    protected void copy(@Nullable CachedBoneFinder mech, BoneSnapshots parts, String boneName) {
        float[] m = mech == null ? null : mech.getBoneValues(boneName);
        var pb = parts.get(boneName);

        if (pb.isPresent() && m != null) {
            var p = pb.get();
            p.setTranslation(m[0], m[1], m[2]);
            Bones.setRotX(p, m[3]);
            Bones.setRotY(p, m[4]);
            Bones.setRotZ(p, m[5]);
        }
    }

    /** Moves a left and a right bone outwards while the part is being taken off or put on. */
    private static void moveAway(BoneSnapshots parts, float away, String rightBone, String leftBone) {
        if (away <= 0) return;
        float scale = Math.max(0.001F, 1 - Math.clamp((away - 0.65F) / 0.35F, 0, 1));
        for (String name : List.of(rightBone, leftBone)) {
            float side = name.equals(rightBone) ? -1 : 1;
            parts.ifPresent(name, bone -> {
                bone.setTranslateX(bone.getTranslateX() + side * 48 * away);
                bone.setScale(scale, scale, scale);
            });
        }
    }

    public static class Head<T extends BasePartsItem> extends BasePartsItemRenderer<T> {
        public Head(BasePartsItemModel model) {
            super(model);
        }

        @Override
        public void addRenderData(T animatable, @Nullable RenderData renderData, GeoRenderState renderState, float partialTick) {
            super.addRenderData(animatable, renderData, renderState, partialTick);
            var parentEntity = animatable.getParentEntity();
            float neckPos = 0;
            Vec3 headOffset = Vec3.ZERO;
            if (parentEntity != null && parentEntity.getBodyParts().getItem() instanceof BasePartsItem.Body body) {
                neckPos = body.getNeckPos();
                headOffset = body.getHeadOffset();
            }
            renderState.addGeckolibData(HEAD_OFFSET, headOffset);
            renderState.addGeckolibData(NECK_POS, neckPos);
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<GeoRenderState> renderPassInfo, BoneSnapshots snapshots) {
            var parent = renderPassInfo.getGeckolibData(BONE_FINDER);
            if (parent != null) {
//                copy(parent, snapshots, "root");
                copy(parent, snapshots, "roll");
                copy(parent, snapshots, "hips");
                copy(parent, snapshots, "spine");
                copy(parent, snapshots, "body");
                copy(parent, snapshots, "body_rot");
            }

            Vec3 offset = renderPassInfo.getOrDefaultGeckolibData(HEAD_OFFSET, Vec3.ZERO);
            if (!offset.equals(Vec3.ZERO)) {
                snapshots.ifPresent(snapshots.get("neck").isPresent() ? "neck" : "head_parts", bone ->
                        bone.setTranslation((float) offset.x, (float) offset.y, (float) offset.z));
            }

            JetFold.of(parent).poseHead(snapshots);

            super.adjustModelBonesForRender(renderPassInfo, snapshots);
        }

        @Override
        public void adjustRenderPose(RenderPassInfo<GeoRenderState> renderPassInfo) {
            super.adjustRenderPose(renderPassInfo);

            float neckPos = renderPassInfo.getOrDefaultGeckolibData(NECK_POS, 0f);
            if (neckPos != 0) {
                PoseStack poseStack = renderPassInfo.poseStack();
                poseStack.translate(0, neckPos, 0);
            }
        }
    }

    public static class Body<T extends BasePartsItem> extends BasePartsItemRenderer<T> {
        public Body(BasePartsItemModel model) {
            super(model);
        }

        @Override
        public void addRenderData(T animatable, @Nullable RenderData renderData, GeoRenderState renderState, float partialTick) {
            super.addRenderData(animatable, renderData, renderState, partialTick);
            var pe = animatable.getParentEntity();
            var showLid = pe != null && pe.getHeadParts().getItem() instanceof BasePartsItem.Head head && head.isFullCovered();
            renderState.addGeckolibData(SHOW_LID, showLid);
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<GeoRenderState> renderPassInfo, BoneSnapshots snapshots) {
            var parent = renderPassInfo.getGeckolibData(BONE_FINDER);
            if (parent != null) {
                copy(parent, snapshots, "root");
                copy(parent, snapshots, "roll");
                copy(parent, snapshots, "hips");
                copy(parent, snapshots, "spine");
                copy(parent, snapshots, "body");
                copy(parent, snapshots, "body_rot");
            }

            var showLid = renderPassInfo.getOrDefaultGeckolibData(SHOW_LID, false);
            var lid = snapshots.get("body_lid");
            if (lid.isPresent()) {
                Bones.setHidden(lid.get(), !showLid);
            }

            super.adjustModelBonesForRender(renderPassInfo, snapshots);
        }
    }

    public static class Arm<T extends BasePartsItem> extends BasePartsItemRenderer<T> {
        public Arm(BasePartsItemModel model) {
            super(model);
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<GeoRenderState> renderPassInfo, BoneSnapshots snapshots) {
            var parent = renderPassInfo.getGeckolibData(BONE_FINDER);
            if (parent != null) {
//                copy(parent, snapshots, "root");
                copy(parent, snapshots, "roll");
                copy(parent, snapshots, "hips");
                copy(parent, snapshots, "spine");
                copy(parent, snapshots, "body");
                copy(parent, snapshots, "body_rot");
                copy(parent, snapshots, "right_shoulder");
                copy(parent, snapshots, "right_upper_arm");
                copy(parent, snapshots, "right_lower_arm");
                copy(parent, snapshots, "left_shoulder");
                copy(parent, snapshots, "left_upper_arm");
                copy(parent, snapshots, "left_lower_arm");
                moveAway(snapshots, renderPassInfo.getOrDefaultGeckolibData(LIMBS_AWAY, 0F), "right_shoulder", "left_shoulder");
            }

            super.adjustModelBonesForRender(renderPassInfo, snapshots);
        }
    }

    public static class Legs<T extends BasePartsItem> extends BasePartsItemRenderer<T> {
        public Legs(BasePartsItemModel model) {
            super(model);
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<GeoRenderState> renderPassInfo, BoneSnapshots snapshots) {
            var parent = renderPassInfo.getGeckolibData(BONE_FINDER);
            if (parent != null) {
                copy(parent, snapshots, "root");
                copy(parent, snapshots, "roll");
                copy(parent, snapshots, "hips");
                copy(parent, snapshots, "right_upper_leg");
                copy(parent, snapshots, "right_lower_leg");
                copy(parent, snapshots, "right_foot");
                copy(parent, snapshots, "left_upper_leg");
                copy(parent, snapshots, "left_lower_leg");
                copy(parent, snapshots, "left_foot");
                moveAway(snapshots, renderPassInfo.getOrDefaultGeckolibData(LIMBS_AWAY, 0F), "right_upper_leg", "left_upper_leg");
            }

            super.adjustModelBonesForRender(renderPassInfo, snapshots);
        }
    }

    public static class Weapon<T extends BasePartsItem.Weapon> extends BasePartsItemRenderer<T> {
        public Weapon(BasePartsItemModel model) {
            super(model);
        }

        @Override
        public void adjustModelBonesForRender(RenderPassInfo<GeoRenderState> renderPassInfo, BoneSnapshots snapshots) {
            super.adjustModelBonesForRender(renderPassInfo, snapshots);

            // マズルフラッシュの位置をモデル位置と同期したいんだけど、なんか上手く動かないので無効化。getWorldPositionが常に0ってどういうことだ…。
//            var mech = animatable.getParentEntity();
//            if (mech != null) {
//                var bone = model.getBone("muzzle");
//                if (bone.isPresent()) {
//                    var side = animatable.getSide();
//                    var point = animatable.getWeaponAttachPoint();
//                    var bonePos = bone.get().getWorldPosition();
//                    Vec3 posA = new Vec3(bonePos.x, bonePos.y, bonePos.z);
//
//                    if (side != null && point != null) {
//                        if (side == BasePartsItem.AttachSide.RIGHT) {
//                            if (point == BasePartsItem.WeaponInterface.WeaponAttachPoint.ATTACH_POINT_ARM
//                                || point == BasePartsItem.WeaponInterface.WeaponAttachPoint.ATTACH_POINT_HAND
//                            ) {
//                                mech.setMuzzlePosRA(posA);
//                            } else {
//                                mech.setMuzzlePosRS(posA);
//                            }
//                        } else {
//                            if (point == BasePartsItem.WeaponInterface.WeaponAttachPoint.ATTACH_POINT_ARM
//                                    || point == BasePartsItem.WeaponInterface.WeaponAttachPoint.ATTACH_POINT_HAND
//                            ) {
//                                mech.setMuzzlePosLA(posA);
//                            } else {
//                                mech.setMuzzlePosLS(posA);
//                            }
//                        }
//                    }
//                }
//            }
        }
    }

    public static class Generator<T extends BasePartsItem.Generator> extends BasePartsItemRenderer<T> {
        public Generator(BasePartsItemModel model) {
            super(model);
        }
    }

    public static class Booster<T extends BasePartsItem.Booster> extends BasePartsItemRenderer<T> {
        public Booster(BasePartsItemModel model) {
            super(model);
        }
    }

    public static class Extension<T extends BasePartsItem.Extension> extends BasePartsItemRenderer<T> {
        public Extension(BasePartsItemModel model) {
            super(model);
        }
    }

    public static class Magazine<T extends BasePartsItem.Magazine> extends BasePartsItemRenderer<T> {
        public Magazine(BasePartsItemModel model) {
            super(model);
        }
    }

    public static class Fuel<T extends BasePartsItem.Fuel> extends BasePartsItemRenderer<T> {
        public Fuel(BasePartsItemModel model) {
            super(model);
        }
    }
}
