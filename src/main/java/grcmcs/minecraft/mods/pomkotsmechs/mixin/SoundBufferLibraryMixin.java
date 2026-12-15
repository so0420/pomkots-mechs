package grcmcs.minecraft.mods.pomkotsmechs.mixin;

import grcmcs.minecraft.mods.pomkotsmechs.util.CryptoUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.JOrbisAudioStream;
import net.minecraft.client.sounds.LoopingAudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

@Mixin(SoundBufferLibrary.class)
public class SoundBufferLibraryMixin {

    @Inject(
            method = "getStream",
            at = @At("HEAD"),
            cancellable = true
    )
    private void hook(Identifier loc, boolean loop, CallbackInfoReturnable<CompletableFuture<AudioStream>> cir) {
        // 対象以外は何もしない
        if (!loc.getNamespace().equals("pomkotsmechs")) return;
        if (!loc.getPath().endsWith(".ogg")) return;
        if (!loc.getPath().contains("bgm/")) return;

        // 差し替え
        CompletableFuture<AudioStream> future = CompletableFuture.supplyAsync(() -> {
            try {
                Identifier encrypted = Identifier.fromNamespaceAndPath(
                        loc.getNamespace(),
                        loc.getPath().replace(".ogg", ".dat")
                );

                InputStream dat = Minecraft.getInstance()
                        .getResourceManager()
                        .open(encrypted);

                InputStream decrypted = CryptoUtil.decrypt(dat);

                // PORT-NOTE(26.3): OggAudioStream was replaced by JOrbisAudioStream in vanilla.
                return loop
                        ? new LoopingAudioStream(JOrbisAudioStream::new, decrypted)
                        : new JOrbisAudioStream(decrypted);

            } catch (IOException e) {
                throw new CompletionException(e);
            }
        }, Util.backgroundExecutor());

        cir.setReturnValue(future);
    }
}
