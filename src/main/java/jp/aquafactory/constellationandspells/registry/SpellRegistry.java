package jp.aquafactory.constellationandspells.registry;

import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import jp.aquafactory.constellationandspells.ConstellationnSpells;
import jp.aquafactory.constellationandspells.spell.aquariuscurrent.AquariusCurrentSpell;
import jp.aquafactory.constellationandspells.spell.ariesbreaker.AriesBreakerSpell;
import jp.aquafactory.constellationandspells.spell.cancerpincer.CancerPincerSpell;
import jp.aquafactory.constellationandspells.spell.capricornushorn.CapricornusHornSpell;
import jp.aquafactory.constellationandspells.spell.horoscope.HoroscopeSpell;
import jp.aquafactory.constellationandspells.spell.stardust.StardustSpell;
import jp.aquafactory.constellationandspells.spell.stargazing.StargazingSpell;
import jp.aquafactory.constellationandspells.spell.taurusshell.TaurusShellSpell;
import jp.aquafactory.constellationandspells.spell.virgoheal.VirgoHealSpell;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class SpellRegistry {
    public static final DeferredRegister<AbstractSpell> SPELLS = DeferredRegister.create(
            io.redspace.ironsspellbooks.api.registry.SpellRegistry.SPELL_REGISTRY_KEY,
            ConstellationnSpells.MODID
    );

    public static final DeferredHolder<AbstractSpell, StardustSpell> STARDUST = SPELLS.register("stardust", StardustSpell::new);
    public static final DeferredHolder<AbstractSpell, HoroscopeSpell> HOROSCOPE = SPELLS.register("horoscope", HoroscopeSpell::new);
    public static final DeferredHolder<AbstractSpell, StargazingSpell> STARGAZING = SPELLS.register("stargazing", StargazingSpell::new);
    public static final DeferredHolder<AbstractSpell, CapricornusHornSpell> CAPRICORNUS_HORN = SPELLS.register("capricornus_horn", CapricornusHornSpell::new);
    public static final DeferredHolder<AbstractSpell, VirgoHealSpell> VIRGO_HEAL = SPELLS.register("virgo_heal", VirgoHealSpell::new);
    public static final DeferredHolder<AbstractSpell, AquariusCurrentSpell> AQUARIUS_CURRENT = SPELLS.register("aquarius_current", AquariusCurrentSpell::new);
    public static final DeferredHolder<AbstractSpell, AriesBreakerSpell> ARIES_BREAKER = SPELLS.register("aries_breaker", AriesBreakerSpell::new);
    public static final DeferredHolder<AbstractSpell, TaurusShellSpell> TAURUS_SHELL = SPELLS.register("taurus_shell", TaurusShellSpell::new);
    public static final DeferredHolder<AbstractSpell, CancerPincerSpell> CANCER_PINCER = SPELLS.register("cancer_pincer", CancerPincerSpell::new);

    private SpellRegistry() {}
}
