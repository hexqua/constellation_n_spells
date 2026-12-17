package jp.aquafactory.constellationandspells.spell.ariesbreaker;

import jp.aquafactory.constellationandspells.particle.AdditiveGlowParticleOptions;
import jp.aquafactory.constellationandspells.registry.ParticleRegistry;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.FastColor.ARGB32;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class AriesBreakerEffects {
    private static final int SCARLET = 0xFF492D;
    private static final int AMBER = 0xFFC261;

    private AriesBreakerEffects() {}

    static void trail(ServerLevel level, LivingEntity caster, Vec3 previous, Vec3 direction) {
        var current = caster.position();
        double distance = previous.distanceTo(current);
        if (distance < 1e-4) return;

        var flank = new Vec3(-direction.z, 0, direction.x);
        double halfWidth = caster.getBbWidth() * 0.5;
        double height = caster.getBbHeight();
        var sparks = particle(ParticleRegistry.ADDITIVE_GLOWING_SPARK.get(), SCARLET, 0.19f, 14, 4);
        var rhombi = particle(ParticleRegistry.ADDITIVE_RHOMBUS.get(), AMBER, 0.16f, 15, 3);
        var embers = particle(ParticleRegistry.ADDITIVE_SPARK.get(), AMBER, 0.12f, 12, 3);
        int samples = Mth.clamp(Mth.ceil(distance / 0.36), 1, 3);
        var random = level.random;
        // 1 tick 分の移動区間にも粒子を置き、両脇の軌跡が点々と途切れないようにする。
        for (int sample = 0; sample < samples; sample++) {
            for (int side = -1; side <= 1; side += 2) {
                var outward = flank.scale(side);
                var base = previous.lerp(current, (sample + random.nextDouble()) / samples);
                var position = base.add(outward.scale(halfWidth + 0.12 + random.nextDouble() * 0.25))
                        .add(0, height * (0.42 + random.nextDouble() * 0.29), 0);
                var velocity = direction.scale(-0.035).add(outward.scale(0.02)).add(0, 0.018, 0);
                send(level, (sample + side + 1) % 3 == 0 ? rhombi : sparks, position, velocity);
            }
        }

        // 腰より低い位置に細かい火花を足し、視点の高さを空けながら両脇の光をつなぐ。
        var wake = previous.lerp(current, 0.35).add(0, height * 0.36, 0);
        level.sendParticles(embers, wake.x, wake.y, wake.z, samples, 0.24, 0.13, 0.24, 0.028);
    }

    static void hit(ServerLevel level, LivingEntity caster, Vec3 direction) {
        var point = caster.getBoundingBox().getCenter().add(direction.scale(caster.getBbWidth() * 0.75));
        burst(level, point, direction, false);
    }

    static void wallImpact(ServerLevel level, LivingEntity entity, Vec3 blocked, boolean launchedTarget) {
        var direction = new Vec3(blocked.x, 0, blocked.z).normalize();
        var point = entity.getBoundingBox().getCenter().add(direction.scale(entity.getBbWidth() * 0.42));
        // 粒子はブロックに遮られるので、壁の手前を起点にして反対側へ散らす。
        burst(level, point, direction.reverse(), launchedTarget);
    }

    private static void burst(ServerLevel level, Vec3 point, Vec3 direction, boolean heavy) {
        float scale = heavy ? 1.35f : 1.0f;
        var flash = particle(ParticleRegistry.ADDITIVE_GLOWING_SPARK.get(), AMBER, 0.32f * scale, 5, 1);
        var sparks = particle(ParticleRegistry.ADDITIVE_SPARK.get(), SCARLET, 0.115f * scale, 10, 4);
        var rhombi = particle(ParticleRegistry.ADDITIVE_RHOMBUS.get(), AMBER, 0.14f * scale, 12, 3);
        send(level, flash, point, direction.scale(0.025));
        var flank = new Vec3(-direction.z, 0, direction.x);
        int count = heavy ? 18 : 12;
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2 * i / count;
            var outward = flank.scale(Math.cos(angle)).add(0, Math.sin(angle) * 0.76, 0);
            var velocity = outward.scale((i % 2 == 0 ? 0.16 : 0.10) * scale)
                    .add(direction.scale(0.07)).add(0, 0.035, 0);
            send(level, i % 3 == 0 ? rhombi : sparks, point.add(outward.scale(0.11)), velocity);
        }
    }

    private static AdditiveGlowParticleOptions particle(ParticleType<AdditiveGlowParticleOptions> type, int color,
                                                       float size, int lifetime, int variance) {
        return new AdditiveGlowParticleOptions(type, size, ARGB32.red(color) / 255f, ARGB32.green(color) / 255f,
                ARGB32.blue(color) / 255f, 1, lifetime, variance,
                0.8f, 1.2f, 0.65f, 0.92f, 0.06f, 0.50f, 0.45f, true);
    }

    private static void send(ServerLevel level, AdditiveGlowParticleOptions particle, Vec3 position, Vec3 velocity) {
        // count=0 で指定した方向の初速をそのまま送る。
        level.sendParticles(particle, position.x, position.y, position.z, 0, velocity.x, velocity.y, velocity.z, 1);
    }
}
