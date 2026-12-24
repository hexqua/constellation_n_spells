package jp.aquafactory.constellationandspells.spell.taurusshell;

import jp.aquafactory.constellationandspells.ConstellationnSpells;
import jp.aquafactory.constellationandspells.spell.cancerpincer.CancerPincerDefense;
import jp.aquafactory.constellationandspells.registry.EffectRegistry;
import jp.aquafactory.constellationandspells.registry.SoundRegistry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

@EventBusSubscriber(modid = ConstellationnSpells.MODID)
public final class TaurusShellDefense {
    private static final int PROTECTION_TICKS = 20;

    private TaurusShellDefense() {}

    // Iron's Spellbooks の通常優先度の被弾判定より先に止めて詠唱を維持する。
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void protect(LivingIncomingDamageEvent event) {
        var entity = event.getEntity();
        var source = event.getSource();
        if (!(entity.level() instanceof ServerLevel level) || !entity.isAlive()
                || !(event.getAmount() > 0)
                || (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !source.is(DamageTypes.FELL_OUT_OF_WORLD))) {
            return;
        }

        // 同じ優先度の購読順に依存せず、能動的なパリィを先に判定する。
        CancerPincerDefense.protect(event);
        if (event.isCanceled() || !entity.hasEffect(EffectRegistry.TAURUS_SHELL)) return;
        var state = entity.getExistingDataOrNull(TaurusShellState.TYPE);
        if (state == null) {
            return;
        }
        long tick = level.getGameTime();
        if (state.protectsAt(tick)) {
            event.setCanceled(true);
            return;
        }
        if (state.remaining() > 0) {
            float remaining = Math.max(0, state.remaining() - event.getAmount());
            entity.setData(TaurusShellState.TYPE, new TaurusShellState(state.maximum(), remaining, tick + PROTECTION_TICKS));
            event.setCanceled(true);
            level.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                    SoundRegistry.TAURUS_SHELL_DEFLECT.get(), SoundSource.PLAYERS, 1, 1);
        }
    }
}
