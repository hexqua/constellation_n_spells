package jp.aquafactory.constellationandspells.mixin;

import jp.aquafactory.constellationandspells.spell.ariesbreaker.AriesBreakerRuntime;
import jp.aquafactory.constellationandspells.spell.cancerpincer.CancerPincerRuntime;
import net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
abstract class AriesBreakerServerMovementMixin {
    @Shadow public ServerPlayer player;
    @Shadow private int awaitingTeleport;
    @Shadow @Nullable private Vec3 awaitingPositionFromClient;

    @ModifyVariable(method = "handleMovePlayer", argsOnly = true, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V",
            shift = At.Shift.AFTER))
    private ServerboundMovePlayerPacket constellationandspells$acceptOnlyRotationDuringDash(ServerboundMovePlayerPacket packet) {
        if (!AriesBreakerRuntime.isDashing(player) && !CancerPincerRuntime.frozen(player)) return packet;
        // 不正な座標や回転のパケットは置き換えず、バニラの検証に渡す。
        if (Double.isNaN(packet.getX(0)) || Double.isNaN(packet.getY(0)) || Double.isNaN(packet.getZ(0))
                || !Float.isFinite(packet.getYRot(0)) || !Float.isFinite(packet.getXRot(0))) return packet;
        return new ServerboundMovePlayerPacket.Rot(packet.getYRot(player.getYRot()),
                packet.getXRot(player.getXRot()), player.onGround());
    }

    @Inject(method = "handleAcceptTeleportPacket", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V",
            shift = At.Shift.AFTER))
    private void constellationandspells$keepDashPositionOnTeleportAck(ServerboundAcceptTeleportationPacket packet, CallbackInfo ci) {
        if (packet.getId() == awaitingTeleport && awaitingPositionFromClient != null && AriesBreakerRuntime.isDashing(player)) {
            // 前の突進終了の確認が遅れて届いても、次の突進を以前の停止位置に巻き戻さない。
            awaitingPositionFromClient = player.position();
        }
    }
}
