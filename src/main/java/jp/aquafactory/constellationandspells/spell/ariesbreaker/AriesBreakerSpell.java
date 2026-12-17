package jp.aquafactory.constellationandspells.spell.ariesbreaker;

import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastResult;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.capabilities.magic.RecastInstance;
import io.redspace.ironsspellbooks.damage.SpellDamageSource;
import jp.aquafactory.constellationandspells.ConstellationnSpells;
import jp.aquafactory.constellationandspells.magic.ZodiacSchool;
import jp.aquafactory.constellationandspells.registry.SoundRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

public final class AriesBreakerSpell extends AbstractSpell {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(ConstellationnSpells.MODID, "aries_breaker");
    private static final int RECAST_WINDOW = 100;
    private final DefaultConfig config =
            new DefaultConfig()
                    .setMinRarity(SpellRarity.RARE)
                    .setSchoolResource(ZodiacSchool.SCHOOL_RESOURCE)
                    .setMaxLevel(8)
                    .setCooldownSeconds(12)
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
                Component.translatable("ui.irons_spellbooks.recast_count", getRecastCount(level, caster))
        );
    }

    private float getDamage(int level, LivingEntity caster) {
        return getSpellPower(level, caster) / 100.0f;
    }

    private float getImpactDamage(int level, LivingEntity caster) {
        return 2 * getSpellPower(level, caster) / 100.0f;
    }

    @Override
    public int getRecastCount(int spellLevel, @Nullable LivingEntity caster) {
        return Math.min(8, 2 + spellLevel / 2);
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
    public CastResult canBeCastedBy(int spellLevel, CastSource castSource, MagicData magicData, Player player) {
        if (player instanceof ServerPlayer serverPlayer && AriesBreakerRuntime.isDashing(serverPlayer)) {
            return new CastResult(CastResult.Type.FAILURE, Component.translatable("ui.constellationandspells.during_dash").withStyle(ChatFormatting.RED));
        }
        return super.canBeCastedBy(spellLevel, castSource, magicData, player);
    }

    @Override
    public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity caster, MagicData magicData) {
        return caster instanceof ServerPlayer player && AriesBreakerRuntime.canStart(player) && !AriesBreakerRuntime.isDashing(player);
    }

    @Override
    public SpellDamageSource getDamageSource(@Nullable Entity projectile, Entity attacker) {
        return new AriesBreakerDamageSource(projectile == null ? attacker : projectile, attacker, this);
    }

    @Override
    public void onCast(Level level, int spellLevel, LivingEntity caster, CastSource source, MagicData magicData) {
        if (!(caster instanceof ServerPlayer player) || !AriesBreakerRuntime.canStart(player)
                || AriesBreakerRuntime.isDashing(player)) return;
        var recasts = magicData.getPlayerRecasts();
        if (!recasts.hasRecastForSpell(this)) {
            recasts.addRecast(new RecastInstance(getSpellId(), spellLevel, getRecastCount(spellLevel, player),
                    RECAST_WINDOW, source, null), magicData);
        }
        AriesBreakerRuntime.start(player, this, getDamage(spellLevel, player), getImpactDamage(spellLevel, player));
        super.onCast(level, spellLevel, caster, source, magicData);
    }
}
