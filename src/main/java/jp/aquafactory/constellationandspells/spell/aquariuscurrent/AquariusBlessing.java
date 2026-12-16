package jp.aquafactory.constellationandspells.spell.aquariuscurrent;

import jp.aquafactory.constellationandspells.ConstellationnSpells;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class AquariusBlessing extends MobEffect {
    private static final ResourceLocation MODIFIER_ID =
            ResourceLocation.fromNamespaceAndPath(ConstellationnSpells.MODID, "aquarius_blessing");

    public AquariusBlessing() {
        super(MobEffectCategory.BENEFICIAL, 0x78C8FF);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, MODIFIER_ID, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL,
                amplifier -> AquariusCurrentSpell.getSwiftSpeed(amplifier + 1) / 100.0 - 1);
        addAttributeModifier(Attributes.STEP_HEIGHT, MODIFIER_ID, AttributeModifier.Operation.ADD_VALUE,
                amplifier -> 1.5);
    }
}
