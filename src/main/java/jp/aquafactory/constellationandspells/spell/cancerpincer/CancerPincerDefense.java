package jp.aquafactory.constellationandspells.spell.cancerpincer;

import jp.aquafactory.constellationandspells.ConstellationnSpells;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

public final class CancerPincerDefense {
    public static final TagKey<DamageType> IGNORED = TagKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(ConstellationnSpells.MODID, "cancer_pincer_ignored"));
    private static final double MIN_DOT = Math.cos(Math.toRadians(100));

    private CancerPincerDefense() {}

    public static void protect(LivingIncomingDamageEvent event) {
        var caster = event.getEntity();
        if (CancerPincerRuntime.protectedNow(caster)) {
            event.setCanceled(true);
            return;
        }
        var guard = CancerPincerRuntime.currentGuard(caster);
        if (guard == null) return;
        var source = event.getSource();
        if (!source.is(DamageTypes.FELL_OUT_OF_WORLD)) {
            if (source.is(IGNORED)) return;
            if (!inFront(caster, source, guard.direction())) {
                CancerPincerRuntime.release(caster, false);
                return;
            }
        }

        // 反撃先でもパリィが成立するため、再入前に受付を消費して無敵に移る。
        event.setCanceled(true);
        CancerPincerRuntime.succeed(caster, guard);
        CancerPincerRetaliation.strike(caster, source, guard.baseDamage() + event.getAmount() * guard.rate());
    }

    private static boolean inFront(LivingEntity caster, DamageSource source, Vec3 facing) {
        var direct = source.getDirectEntity();
        Vec3 incoming;
        if (direct instanceof Projectile projectile && projectile.getDeltaMovement().lengthSqr() > 1.0E-10) {
            incoming = projectile.getDeltaMovement().reverse();
        } else {
            var origin = source.getSourcePosition();
            if (origin == null && direct != null) origin = direct.position();
            if (origin == null && source.getEntity() != null) origin = source.getEntity().position();
            if (origin == null) return true;
            incoming = origin.subtract(caster.position());
        }
        double horizontal = incoming.horizontalDistance();
        return horizontal < 1.0E-5 || facing.dot(incoming) / horizontal >= MIN_DOT - 1.0E-7;
    }
}
