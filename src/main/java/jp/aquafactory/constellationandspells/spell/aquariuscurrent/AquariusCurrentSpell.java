package jp.aquafactory.constellationandspells.spell.aquariuscurrent;

import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import jp.aquafactory.constellationandspells.ConstellationnSpells;
import jp.aquafactory.constellationandspells.magic.ZodiacSchool;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;

public final class AquariusCurrentSpell extends AbstractSpell {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(ConstellationnSpells.MODID, "aquarius_current");
    private final DefaultConfig config =
            new DefaultConfig()
                    .setMinRarity(SpellRarity.RARE)
                    .setSchoolResource(ZodiacSchool.SCHOOL_RESOURCE)
                    .setMaxLevel(4)
                    .setCooldownSeconds(30)
                    .build();

    public AquariusCurrentSpell() {
        baseSpellPower = 0;
        spellPowerPerLevel = 50;
        baseManaCost = 60;
        manaCostPerLevel = 15;
        castTime = 0;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int level, LivingEntity caster) {
        return List.of(
                Component.translatable("ui.constellationandspells.river_size",
                        Utils.stringTruncation(getRiverSizeWidth(level, caster), 1),
                        Utils.stringTruncation(getRiverSizeLength(level, caster), 1)),
                Component.translatable("ui.constellationandspells.swift_rate", Utils.stringTruncation(getSwiftSpeed(level), 0)),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(getDurationTick(), 1))
        );
    }

    private float getRiverSizeWidth(int level, LivingEntity caster){
        return Math.min(4, 1 + getSpellPower(level, caster) / 50.0f);
    }

    private float getRiverSizeLength(int level, LivingEntity caster){
        return Math.min(32, 16 + getSpellPower(level, caster) / 20.0f);
    }

    static float getSwiftSpeed(int level){
        return Math.min(200, 100 + 40 + (level - 1) * 20);
    }

    private int getDurationTick(){
        return 20 * 20;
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
    public void onCast(Level level, int spellLevel, LivingEntity caster, CastSource source, MagicData magicData) {
        if (level instanceof ServerLevel server) {
            AquariusCurrentField.place(server, caster, getRiverSizeWidth(spellLevel, caster),
                    getRiverSizeLength(spellLevel, caster), getDurationTick(), spellLevel);
        }
        super.onCast(level, spellLevel, caster, source, magicData);
    }
}
