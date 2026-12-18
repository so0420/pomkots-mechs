package grcmcs.minecraft.mods.pomkotsmechs.geo;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.LoopType;
import com.geckolib.animation.object.PlayState;
import com.geckolib.animation.state.AnimationPoint;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;

/** 26.3 port (GeckoLib 5): keeps the 4.4.9 controller name and forceAnimationReset() semantics. */
public class PomkotsAnimationController<T extends GeoAnimatable> extends AnimationController<T> {
    public PomkotsAnimationController(AnimationStateHandler<T> h) { super("base_controller", 0, h); }

    public PomkotsAnimationController(int ticks, AnimationStateHandler<T> h) { super("base_controller", ticks, h); }

    public PomkotsAnimationController(String name, int ticks, AnimationStateHandler<T> h) { super(name, ticks, h); }

    /**
     * 26.3 port (GeckoLib 5): blend from the pose the model is actually in.
     * <ul>
     *   <li>GeckoLib 5 only keeps the previous animation as the blend source while its timeline time is &gt; 0.
     *       A finished or held animation (time -2, or the trailing reset stage) gives no source, and the blend
     *       then starts from the model bind pose: the arms-out "T pose" seen before the mech jump.</li>
     *   <li>forceAnimationReset() called on every frame of an action's first tick restarts the blend each frame;
     *       keep the original source instead of the new animation's first frame.</li>
     * </ul>
     * GeckoLib 4.4.9 always blended from the current bone snapshot, which these two rules approximate.
     */
    @Override
    public void setAnimation(RawAnimation rawAnimation) {
        AnimationPoint prevPoint = this.animationPoint;
        AnimationPoint prevSource = this.transitionFromPoint;
        RawAnimation prevRaw = this.currentRawAnimation;
        boolean inStartBlend = prevSource != null && this.timeline != null && this.timelineTime >= 0
                && this.timeline.stages().length > 0 && this.timeline.stages()[0].isTransition()
                && this.timelineTime < this.timeline.stages()[0].endTime();

        super.setAnimation(rawAnimation);

        if (this.currentRawAnimation != prevRaw && this.animationPoint == null) {
            if (inStartBlend) {
                this.transitionFromPoint = prevSource;
            } else if (this.transitionFromPoint == null && prevPoint != null) {
                this.transitionFromPoint = prevPoint;
            }
        }
    }

    /**
     * 26.3 port (GeckoLib 5): PlayState.STOP stops the animation, as in 4.4.9.
     * <p>
     * GeckoLib 5 only moves a stopped controller to the end of its animation and lets the timeline run out, but a
     * LOOP (or HOLD_ON_LAST_FRAME) animation never runs out, so it kept playing after STOP: the booster flames stayed
     * lit after boosting, also after the pilot got out. On the switch to STOP the animation is made to play once, so
     * the trailing reset blend runs and the bones go back to their rest pose; once it has run out the controller
     * holds no pose, and the next animation, even the same one, starts fresh.
     */
    @Override
    protected boolean checkControllerState(T animatable, GeoRenderState renderState, AnimatableManager<T> manager, GeoModel<T> geoModel) {
        boolean wasStopped = this.playState == PlayState.STOP;
        boolean animating = super.checkControllerState(animatable, renderState, manager, geoModel);

        if (this.playState == PlayState.STOP) {
            if (!wasStopped) {
                this.currentRawAnimation = null;
                AnimationPoint point = this.animationPoint;
                if (point != null && point.loopType() != LoopType.PLAY_ONCE) {
                    this.animationPoint = new AnimationPoint(point.animation(), point.easingOverride(), LoopType.PLAY_ONCE,
                            point.animTime(), point.keyFramePoints());
                }
            } else if (this.timelineTime == -2.0) {
                this.animationPoint = null;
                this.transitionFromPoint = null;
                this.timeline = null;
            }
        }
        return animating;
    }

    /** 4.4.9 semantics: the next setAnimation() restarts even if it is the same RawAnimation. */
    public void forceAnimationReset() { this.currentRawAnimation = null; }

    public static void forceAnimationReset(AnimationController<?> c) {
        if (c instanceof PomkotsAnimationController<?> p) p.forceAnimationReset();
        else c.reset();
    }
}
