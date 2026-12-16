package jp.aquafactory.constellationandspells.spell.aquariuscurrent.client;

import jp.aquafactory.constellationandspells.ConstellationnSpells;
import jp.aquafactory.constellationandspells.particle.AdditiveGlowParticleOptions;
import jp.aquafactory.constellationandspells.registry.EntityRegistry;
import jp.aquafactory.constellationandspells.registry.ParticleRegistry;
import jp.aquafactory.constellationandspells.spell.aquariuscurrent.AquariusCurrentField;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = ConstellationnSpells.MODID, value = Dist.CLIENT)
public final class AquariusCurrentVisuals {
    private static final int EXPIRY_WARNING_TICKS = 60;
    private static final int EDGE_PULSE_INTERVAL = 16;
    private static final int EDGE_PULSE_TICKS = 4;

    private AquariusCurrentVisuals() {}

    @SubscribeEvent
    public static void registerRenderer(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(EntityRegistry.AQUARIUS_CURRENT.get(), NoopRenderer::new);
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var minecraft = Minecraft.getInstance();
        var level = minecraft.level;
        if (level == null || minecraft.isPaused() || level.getGameTime() % 2 != 0) {
            return;
        }
        // 発生地点が画面外でも、画面内に入る水路の粒子を更新する。
        for (var entity : level.entitiesForRendering()) {
            if (entity instanceof AquariusCurrentField field && !field.isRemoved()) {
                emit(level, field);
            }
        }
    }

    private static void emit(ClientLevel level, AquariusCurrentField field) {
        long age = field.age();
        long remaining = field.duration() - age;
        if (age < 0 || remaining <= 0) {
            return;
        }

        var area = field.area();
        double progress = Math.min(1.0, (age + 1.0) / AquariusCurrentField.DEPLOYMENT_TICKS);
        double visibleLength = area.length() * progress;
        int segments = Math.max(1, (int) Math.ceil(visibleLength / 1.5));
        var random = level.random;
        var spark = Sparks.WATER;
        boolean warningPulse = remaining <= EXPIRY_WARNING_TICKS
                && (EXPIRY_WARNING_TICKS - remaining) % EDGE_PULSE_INTERVAL < EDGE_PULSE_TICKS;
        var edge = warningPulse ? Sparks.EXPIRING_EDGE : Sparks.EDGE;
        var forward = area.forward();
        for (int segment = 0; segment < segments; segment++) {
            double along = visibleLength * (segment + random.nextDouble()) / segments;
            // 消失直前は新しい粒子を出さず、残った粒子が寿命に沿って薄れるようにする。
            if (remaining >= spark.lifetime()) {
                double across = area.width() * (random.nextDouble() - 0.5);
                var point = area.point(along, across, 0.08 + random.nextDouble() * 0.18);
                // 流れる粒子が水路の先端を飛び越えないよう、終端付近では流速を落とす。
                double speed = Math.min(0.13, (visibleLength - along) / spark.lifetime());
                level.addParticle(spark, point.x, point.y, point.z, forward.x * speed, 0.002, forward.z * speed);
            }
            if (segment % 2 == 0 && remaining >= edge.lifetime()) {
                // 縁の左右を交互に光らせ、細い水路でも粒子が連続した壁に見えないようにする。
                int side = (age / 2 + segment / 2) % 2 == 0 ? -1 : 1;
                double across = side * area.width() * (0.43 + random.nextDouble() * 0.06);
                var point = area.point(along, across, 0.18 + random.nextDouble() * 0.17);
                double speed = Math.min(0.07, (visibleLength - along) / edge.lifetime());
                double rise = warningPulse ? 0.035 : 0.012;
                level.addParticle(edge, point.x, point.y, point.z, forward.x * speed, rise, forward.z * speed);
            }
        }

        if (age < AquariusCurrentField.DEPLOYMENT_TICKS) {
            var point = area.point(0.15, area.width() * (random.nextDouble() - 0.5) * 0.25,
                    0.45 + random.nextDouble() * 0.35);
            level.addParticle(Sparks.POUR, point.x, point.y, point.z, forward.x * 0.08, -0.055, forward.z * 0.08);
        }
    }

    private static final class Sparks {
        private static final AdditiveGlowParticleOptions WATER = new AdditiveGlowParticleOptions(
                ParticleRegistry.ADDITIVE_SPARK.get(), 0.10f, 0.42f, 0.76f, 1.0f, 2,
                12, 0, 0.65f, 1.25f, 0.58f, 0.90f, 0.08f, 0.60f, 0.55f, true);
        private static final AdditiveGlowParticleOptions EDGE = new AdditiveGlowParticleOptions(
                ParticleRegistry.ADDITIVE_GLOWING_SPARK.get(), 0.11f, 0.67f, 0.88f, 1.0f, 2,
                10, 0, 0.85f, 1.10f, 0.52f, 0.75f, 0.05f, 0.50f, 0.55f, true);
        private static final AdditiveGlowParticleOptions EXPIRING_EDGE = new AdditiveGlowParticleOptions(
                ParticleRegistry.ADDITIVE_GLOWING_SPARK.get(), 0.16f, 0.90f, 0.96f, 1.0f, 3,
                8, 0, 0.90f, 1.10f, 0.80f, 0.95f, 0.05f, 0.55f, 0.45f, true);
        private static final AdditiveGlowParticleOptions POUR = new AdditiveGlowParticleOptions(
                ParticleRegistry.ADDITIVE_GLOWING_SPARK.get(), 0.18f, 0.56f, 0.86f, 1.0f, 3,
                9, 0, 0.85f, 1.15f, 0.65f, 0.95f, 0.05f, 0.60f, 0.55f, true);
    }
}
