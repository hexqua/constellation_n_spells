package jp.aquafactory.constellationandspells.spell.cancerpincer;

import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.*;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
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

public final class CancerPincerSpell extends AbstractSpell {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(ConstellationnSpells.MODID, "cancer_pincer");
    private final DefaultConfig config =
            new DefaultConfig()
                    .setMinRarity(SpellRarity.RARE)
                    .setSchoolResource(ZodiacSchool.SCHOOL_RESOURCE)
                    .setMaxLevel(6)
                    .setCooldownSeconds(5)
                    .build();

    public CancerPincerSpell() {
        baseSpellPower = 100;
        spellPowerPerLevel = 20;
        baseManaCost = 50;
        manaCostPerLevel = 10;
        castTime = 10;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int level, LivingEntity caster) {
        return List.of(
                Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(getBaseDamage(level, caster), 2)),
                Component.translatable("ui.constellationandspells.reflect_damage", Utils.stringTruncation(getReflectDamageRate(level, caster) * 100, 0))
        );
    }

    private float getBaseDamage(int level, LivingEntity caster){
        return getSpellPower(level, caster) / 10.0f;
    }

    private float getReflectDamageRate(int level, LivingEntity caster){
        return getSpellPower(level, caster) / 100.0f;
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
        return CastType.LONG;
    }

    @Override
    public Optional<SoundEvent> getCastStartSound() {
        return Optional.of(SoundRegistry.ZODIAC_CAST.get());
    }

    @Override
    public Optional<SoundEvent> getCastFinishSound() {
        // todo:良さそうな効果音を作る.
        return Optional.empty();
    }

    @Override
    public AnimationHolder getCastStartAnimation() {
        return SpellAnimations.ANIMATION_CONTINUOUS_CAST_ONE_HANDED;
    }

    @Override
    public AnimationHolder getCastFinishAnimation() {
        return SpellAnimations.ANIMATION_LONG_CAST_FINISH;
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, CastSource source, MagicData magicData) {
        if (!level.isClientSide) {
            CancerPincerRuntime.guard(caster, getBaseDamage(spellLevel, caster), getReflectDamageRate(spellLevel, caster));
        }
        super.onCast(level, spellLevel, caster, source, magicData);
    }

    @Override
    public void onServerPreCast(Level level, int spellLevel, LivingEntity caster, MagicData magicData) {
        super.onServerPreCast(level, spellLevel, caster, magicData);
        CancerPincerRuntime.begin(caster);
    }

    @Override
    public void onServerCastComplete(Level level, int spellLevel, LivingEntity caster, MagicData magicData, boolean cancelled) {
        // ISB のモブは中断時も cancelled=false を渡すため、未発動の詠唱だけを復元する。
        CancerPincerRuntime.interrupt(caster);
        super.onServerCastComplete(level, spellLevel, caster, magicData, cancelled);
    }
}
