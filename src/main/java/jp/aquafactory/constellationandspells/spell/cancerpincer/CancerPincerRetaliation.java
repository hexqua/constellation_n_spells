package jp.aquafactory.constellationandspells.spell.cancerpincer;

import io.redspace.ironsspellbooks.damage.DamageSources;
import io.redspace.ironsspellbooks.entity.mobs.IMagicSummon;
import jp.aquafactory.constellationandspells.registry.SpellRegistry;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.projectile.Projectile;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.UUID;

final class CancerPincerRetaliation {
    private CancerPincerRetaliation() {}

    static void strike(LivingEntity caster, DamageSource source, float amount) {
        var target = resolve(caster, source);
        if (target == null) return;
        var position = target.position();
        var damage = SpellRegistry.CANCER_PINCER.get().getDamageSource(caster);
        if (DamageSources.applyDamage(target, amount, damage)) {
            CancerPincerClaw.strike(caster, position);
        }
    }

    @Nullable
    static LivingEntity resolve(LivingEntity caster, DamageSource source) {
        Entity current = source.getEntity();
        if (current == null) current = source.getDirectEntity();
        var visited = new HashSet<UUID>();
        LivingEntity target = null;
        while (current != null && current.level() == caster.level() && visited.add(current.getUUID())) {
            if (current == caster) return null;
            if (current instanceof LivingEntity living && living.isAlive() && !living.isSpectator()) {
                target = living;
            }
            current = owner(current);
        }
        return target;
    }

    @Nullable
    private static Entity owner(Entity entity) {
        if (entity instanceof Projectile projectile) return projectile.getOwner();
        if (entity instanceof IMagicSummon summon) return summon.getSummoner();
        if (entity instanceof OwnableEntity pet) return pet.getOwner();
        return null;
    }
}
