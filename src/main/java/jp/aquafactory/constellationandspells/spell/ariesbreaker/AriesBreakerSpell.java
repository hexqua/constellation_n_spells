package jp.aquafactory.constellationandspells.spell.ariesbreaker;

import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import jp.aquafactory.constellationandspells.ConstellationnSpells;
import jp.aquafactory.constellationandspells.magic.ZodiacSchool;
import jp.aquafactory.constellationandspells.registry.SoundRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

public final class AriesBreakerSpell extends AbstractSpell {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(ConstellationnSpells.MODID, "aries_breaker");
    private final DefaultConfig config =
            new DefaultConfig()
                    .setMinRarity(SpellRarity.RARE)
                    .setSchoolResource(ZodiacSchool.SCHOOL_RESOURCE)
                    .setMaxLevel(8)
                    .setCooldownSeconds(1)
                    .build();

    public AriesBreakerSpell() {
        baseSpellPower = 200;
        spellPowerPerLevel = 50;
        baseManaCost = 60;
        manaCostPerLevel = 5;
        castTime = 0;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int level, LivingEntity caster) {
        return List.of(
                Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getDamage(level, caster), 2)),
                Component.translatable("ui.irons_spellbooks.impact_damage", Utils.stringTruncation(getImpactDamage(level, caster), 2)),
                Component.translatable("ui.irons_spellbooks.recast_count", getCastCount(level))
        );
    }

    private float getDamage(int level, LivingEntity caster){
        return getSpellPower(level, caster) / 100.0f;
    }

    private float getImpactDamage(int level, LivingEntity caster){
        return 2 * getSpellPower(level, caster) / 100.0f;
    }

    private int getCastCount(int level){
        // 意図的に小数点を省く.
        return Math.min(8 ,2 + level / 2);
    }

    @Override
    public ResourceLocation getSpellResource() {
        return ID;
    }

    @Override
    public DefaultConfig getDefaultConfig() {
        return config;
    }

    @Override
    public CastType getCastType() {
        return CastType.INSTANT;
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        return Optional.of(SoundRegistry.STELLAR_LAUNCH.get());
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, CastSource source, MagicData magicData) {
        // todo:実装.
        super.onCast(level, spellLevel, caster, source, magicData);
    }
}
