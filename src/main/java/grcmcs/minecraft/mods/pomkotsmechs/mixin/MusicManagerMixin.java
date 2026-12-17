package grcmcs.minecraft.mods.pomkotsmechs.mixin;

import grcmcs.minecraft.mods.pomkotsmechs.client.sound.PomkotsBGMManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.MusicManager;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MusicManager.class)
public class MusicManagerMixin {

    @Shadow
    private int nextSongDelay;

    @Shadow
    private float currentGain;

    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void onTick(CallbackInfo ci) {
        if (PomkotsBGMManager.isSuppressingVanilla()) {
            // バニラBGMを止め続ける
            nextSongDelay = 20 * 60 * 60;
            MusicManager self = (MusicManager)(Object)this;
            // 流れてたら止める
            self.stopPlaying();

            // FIX(26.3): MusicManager fades vanilla music through the MUSIC category gain, which our BGM also plays in.
            // With vanilla music stopped the fade never finishes, so a lowered gain would stay and mute our BGM.
            if (this.currentGain != 1.0F) {
                this.currentGain = 1.0F;
                this.minecraft.getSoundManager().updateCategoryVolume(SoundSource.MUSIC, 1.0F);
            }
        }
    }
}
