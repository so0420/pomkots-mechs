package grcmcs.minecraft.mods.pomkotsmechs.mixin;

import com.llamalad7.mixinextras.injector.WrapWithCondition;
import grcmcs.minecraft.mods.pomkotsmechs.util.Utils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * FIX(26.3): in 1.20.1 LocalPlayer.swing sent ServerboundSwingPacket itself, so LocalPlayerMixin's cancel also stopped
 * the server from showing the pilot's arm swing to other players. In 26.3 Minecraft.startAttack/continueAttack send
 * ServerboundPunchPacket separately and the server swings the arm on receipt, so suppress that packet while riding.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftPunchMixin {
    @WrapWithCondition(
            method = {"startAttack", "continueAttack"},
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;send(Lnet/minecraft/network/protocol/Packet;)V")
    )
    private boolean pomkotsmechs$suppressPunchWhileRiding(ClientPacketListener connection, Packet<?> packet) {
        return !(packet instanceof ServerboundPunchPacket && Utils.isRidingPomkotsMechs(((Minecraft) (Object) this).player));
    }
}
