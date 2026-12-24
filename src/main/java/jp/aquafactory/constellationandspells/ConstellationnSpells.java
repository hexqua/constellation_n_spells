package jp.aquafactory.constellationandspells;

import jp.aquafactory.constellationandspells.datagen.DataGenerators;
import jp.aquafactory.constellationandspells.config.ServerConfig;
import jp.aquafactory.constellationandspells.network.SchoolPowerSharingSync;
import jp.aquafactory.constellationandspells.registry.BlockRegistry;
import jp.aquafactory.constellationandspells.registry.BlockEntityRegistry;
import jp.aquafactory.constellationandspells.registry.ArmorMaterialRegistry;
import jp.aquafactory.constellationandspells.registry.CreativeTabRegistry;
import jp.aquafactory.constellationandspells.registry.ItemRegistry;
import jp.aquafactory.constellationandspells.registry.AttributeRegistry;
import jp.aquafactory.constellationandspells.registry.ZodiacSchoolRegistry;
import jp.aquafactory.constellationandspells.registry.EntityRegistry;
import jp.aquafactory.constellationandspells.registry.ParticleRegistry;
import jp.aquafactory.constellationandspells.registry.RecipeSerializerRegistry;
import jp.aquafactory.constellationandspells.registry.EffectRegistry;
import jp.aquafactory.constellationandspells.registry.SoundRegistry;
import jp.aquafactory.constellationandspells.registry.SpellRegistry;
import jp.aquafactory.constellationandspells.spell.capricornushorn.CapricornusHornShakePayload;
import jp.aquafactory.constellationandspells.spell.ariesbreaker.AriesBreakerInputPayload;
import jp.aquafactory.constellationandspells.spell.ariesbreaker.AriesBreakerMotionPayload;
import jp.aquafactory.constellationandspells.spell.cancerpincer.CancerPincerMotionPayload;
import jp.aquafactory.constellationandspells.spell.stardust.StardustImpactPayload;
import jp.aquafactory.constellationandspells.spell.taurusshell.TaurusShellState;
import jp.aquafactory.constellationandspells.spell.virgoheal.VirgoHealPulsePayload;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.common.Mod;

@Mod(ConstellationnSpells.MODID)
public class ConstellationnSpells {
    public static final String MODID = "constellationandspells";

    public ConstellationnSpells(IEventBus modEventBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC);
        SchoolPowerSharingSync.register(modEventBus);
        BlockRegistry.BLOCKS.register(modEventBus);
        BlockEntityRegistry.BLOCK_ENTITIES.register(modEventBus);
        modEventBus.addListener(BlockEntityRegistry::registerCapabilities);
        ItemRegistry.ITEMS.register(modEventBus);
        ArmorMaterialRegistry.ARMOR_MATERIALS.register(modEventBus);
        AttributeRegistry.ATTRIBUTES.register(modEventBus);
        ZodiacSchoolRegistry.SCHOOLS.register(modEventBus);
        SoundRegistry.SOUNDS.register(modEventBus);
        SpellRegistry.SPELLS.register(modEventBus);
        EntityRegistry.ENTITIES.register(modEventBus);
        ParticleRegistry.PARTICLES.register(modEventBus);
        EffectRegistry.EFFECTS.register(modEventBus);
        TaurusShellState.ATTACHMENTS.register(modEventBus);
        RecipeSerializerRegistry.RECIPE_SERIALIZERS.register(modEventBus);
        RecipeSerializerRegistry.RECIPE_TYPES.register(modEventBus);
        modEventBus.addListener(StardustImpactPayload::register);
        modEventBus.addListener(AriesBreakerInputPayload::register);
        modEventBus.addListener(AriesBreakerMotionPayload::register);
        modEventBus.addListener(CancerPincerMotionPayload::register);
        modEventBus.addListener(CapricornusHornShakePayload::register);
        modEventBus.addListener(VirgoHealPulsePayload::register);
        modEventBus.addListener(AttributeRegistry::modifyEntityAttributes);
        CreativeTabRegistry.CREATIVE_MODE_TABS.register(modEventBus);
        modEventBus.addListener(DataGenerators::gatherData);
    }
}
