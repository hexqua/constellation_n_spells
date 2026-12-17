package jp.aquafactory.constellationandspells.mixin;

import io.redspace.ironsspellbooks.network.casting.CastPacket;
import io.redspace.ironsspellbooks.network.casting.QuickCastPacket;
import jp.aquafactory.constellationandspells.client.AriesBreakerClient;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Connection.class)
abstract class AriesBreakerClientCastMixin {
    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketSendListener;Z)V", at = @At("HEAD"))
    private void constellationandspells$sendDashInputBeforeCast(Packet<?> packet, PacketSendListener listener,
                                                               boolean flush, CallbackInfo ci) {
        if (!(packet instanceof ServerboundCustomPayloadPacket custom)
                || (!(custom.payload() instanceof CastPacket) && !(custom.payload() instanceof QuickCastPacket))) return;
        var player = Minecraft.getInstance().player;
        if (player != null && player.connection.getConnection() == (Object) this) {
            AriesBreakerClient.sendInput(player, true);
        }
    }
}
