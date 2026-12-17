package jp.aquafactory.constellationandspells.spell.ariesbreaker;

import io.redspace.ironsspellbooks.damage.SpellDamageSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;

final class AriesBreakerDamageSource extends SpellDamageSource {
    AriesBreakerDamageSource(Entity projectile, Entity attacker, AriesBreakerSpell spell) {
        super(projectile, attacker, null, spell);
    }

    @Override
    public boolean is(TagKey<DamageType> tag) {
        return tag.equals(DamageTypeTags.BYPASSES_COOLDOWN) || super.is(tag);
    }
}
