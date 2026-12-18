package jp.aquafactory.constellationandspells.spell.taurusshell;

import io.redspace.ironsspellbooks.effect.MagicMobEffect;
import jp.aquafactory.constellationandspells.registry.EffectRegistry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

public final class TaurusShellEffect extends MagicMobEffect {
    public TaurusShellEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x037861);
    }

    static void applyShell(LivingEntity entity, int maximum, int duration) {
        var previous = entity.hasEffect(EffectRegistry.TAURUS_SHELL)
                ? entity.getExistingDataOrNull(TaurusShellState.TYPE) : null;
        var effect = new MobEffectInstance(EffectRegistry.TAURUS_SHELL, duration, 0, false, false, true);
        // 残り時間が長い古い効果があっても、今回の詠唱で置き換える。
        entity.forceAddEffect(effect, entity);
        if (entity.getEffect(EffectRegistry.TAURUS_SHELL) == effect) {
            entity.setData(TaurusShellState.TYPE, new TaurusShellState(maximum, maximum,
                    previous == null ? 0 : previous.protectedUntil()));
        }
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.level() instanceof ServerLevel level) {
            var state = entity.getExistingDataOrNull(TaurusShellState.TYPE);
            return state != null && (state.remaining() > 0 || state.protectsAt(level.getGameTime()));
        }
        return true;
    }

    @Override
    public void onEffectRemoved(LivingEntity entity, int amplifier) {
        entity.removeData(TaurusShellState.TYPE);
    }
}
