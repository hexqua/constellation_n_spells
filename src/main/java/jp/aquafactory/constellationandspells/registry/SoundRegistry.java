package jp.aquafactory.constellationandspells.registry;

import jp.aquafactory.constellationandspells.ConstellationnSpells;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class SoundRegistry {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, ConstellationnSpells.MODID);
    public static final DeferredHolder<SoundEvent, SoundEvent> ZODIAC_CAST = register("zodiac_cast");
    public static final DeferredHolder<SoundEvent, SoundEvent> STELLAR_LAUNCH = register("stellar_launch");
    public static final DeferredHolder<SoundEvent, SoundEvent> STELLAR_IMPACT = register("stellar_impact");
    public static final DeferredHolder<SoundEvent, SoundEvent> ARMOR_EQUIP_CLOTH = register("armor_equip_cloth");
    public static final DeferredHolder<SoundEvent, SoundEvent> STAR_MANA = register("star_mana");
    public static final DeferredHolder<SoundEvent, SoundEvent> MAP_DEPLOY = register("map_deploy");
    public static final DeferredHolder<SoundEvent, SoundEvent> STARCONDENSE_BREAK = register("starcondense_break");
    public static final DeferredHolder<SoundEvent, SoundEvent> VIRGO_START = register("virgo_start");
    public static final DeferredHolder<SoundEvent, SoundEvent> VIRGO_PULSE = register("virgo_pulse");
    public static final DeferredHolder<SoundEvent, SoundEvent> CAPRICORNUS_BLOWN = register("capricornus_blown");
    public static final DeferredHolder<SoundEvent, SoundEvent> CAPRICORNUS_SHOCK = register("capricornus_shock");
    public static final DeferredHolder<SoundEvent, SoundEvent> TAURUS_SHELL_DEFLECT = register("taurus_shell_deflect");

    private SoundRegistry() {}

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(
                ResourceLocation.fromNamespaceAndPath(ConstellationnSpells.MODID, name)));
    }
}
