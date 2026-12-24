package jp.aquafactory.constellationandspells.mixin;

import jp.aquafactory.constellationandspells.spell.cancerpincer.CancerPincerRuntime;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@SuppressWarnings("unused") // constellationandspells.mixins.json から読み込まれる。
@Mixin(LivingEntity.class)
abstract class CancerPincerTravelMixin {
    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    private void constellationandspells$holdDuringPincer(Vec3 input, CallbackInfo ci) {
        var caster = (LivingEntity) (Object) this;
        if (!CancerPincerRuntime.frozen(caster)) return;
        caster.setDeltaMovement(Vec3.ZERO);
        caster.fallDistance = 0;
        ci.cancel();
    }
}
