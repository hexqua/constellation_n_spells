package jp.aquafactory.constellationandspells.mixin;

import jp.aquafactory.constellationandspells.client.AriesBreakerClient;
import jp.aquafactory.constellationandspells.client.CancerPincerClient;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
abstract class AriesBreakerClientTravelMixin {
    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    private void constellationandspells$travelDuringDash(Vec3 input, CallbackInfo ci) {
        var player = (Player) (Object) this;
        if (CancerPincerClient.travel(player) || AriesBreakerClient.travel(player)) ci.cancel();
    }
}
