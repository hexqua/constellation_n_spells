package jp.aquafactory.constellationandspells.spell.cancerpincer;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import jp.aquafactory.constellationandspells.ConstellationnSpells;
import jp.aquafactory.constellationandspells.registry.SpellRegistry;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;

@EventBusSubscriber(modid = ConstellationnSpells.MODID)
public final class CancerPincerRuntime {
    private static final Map<LivingEntity, Stance> ACTIVE = new HashMap<>();
    private static final Map<LivingEntity, Long> PROTECTED = new HashMap<>();

    private sealed interface Stance permits Casting, Guard {
        CancerPincerClaw claw();
    }

    private record Casting(CancerPincerClaw claw, Vec3 velocity, float fallDistance) implements Stance {}
    record Guard(CancerPincerClaw claw, long until, Vec3 direction, float baseDamage, float rate) implements Stance {}

    private CancerPincerRuntime() {}

    static void begin(LivingEntity caster) {
        if (ACTIVE.containsKey(caster)) release(caster, false);
        ACTIVE.put(caster, new Casting(CancerPincerClaw.open(caster), caster.getDeltaMovement(), caster.fallDistance));
        freeze(caster);
    }

    static void guard(LivingEntity caster, float damage, float rate) {
        var stance = ACTIVE.get(caster);
        var claw = stance == null ? CancerPincerClaw.open(caster) : stance.claw();
        claw.lock(caster);
        ACTIVE.put(caster, new Guard(claw, caster.level().getGameTime() + 20,
                Vec3.directionFromRotation(0, caster.getYRot()), damage, rate));
        if (stance == null) freeze(caster);
    }

    private static void freeze(LivingEntity caster) {
        caster.setDeltaMovement(Vec3.ZERO);
        caster.fallDistance = 0;
        sync(caster, CancerPincerMotionPayload.Action.START);
    }

    public static boolean frozen(LivingEntity caster) {
        return !caster.level().isClientSide && ACTIVE.containsKey(caster);
    }

    static Guard currentGuard(LivingEntity caster) {
        if (ACTIVE.get(caster) instanceof Guard guard && caster.level().getGameTime() < guard.until()) return guard;
        return null;
    }

    static boolean protectedNow(LivingEntity caster) {
        return caster.level().getGameTime() < PROTECTED.getOrDefault(caster, 0L);
    }

    static void succeed(LivingEntity caster, Guard guard) {
        ACTIVE.remove(caster);
        PROTECTED.put(caster, caster.level().getGameTime() + 20);
        sync(caster, CancerPincerMotionPayload.Action.END);
        guard.claw().closeAt(caster.position());
    }

    static void interrupt(LivingEntity caster) {
        if (ACTIVE.get(caster) instanceof Casting) release(caster, true);
    }

    static void release(LivingEntity caster, boolean restore) {
        var stance = ACTIVE.remove(caster);
        if (stance == null) return;
        stance.claw().discard();
        if (restore && stance instanceof Casting casting) {
            caster.setDeltaMovement(casting.velocity());
            caster.fallDistance = casting.fallDistance();
            sync(caster, CancerPincerMotionPayload.Action.RESTORE);
        } else {
            sync(caster, CancerPincerMotionPayload.Action.END);
        }
    }

    private static void sync(LivingEntity caster, CancerPincerMotionPayload.Action action) {
        if (caster instanceof ServerPlayer player && !(player instanceof FakePlayer)) {
            PacketDistributor.sendToPlayer(player, new CancerPincerMotionPayload(action));
        }
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        PROTECTED.entrySet().removeIf(entry -> entry.getKey().level().getGameTime() >= entry.getValue());
        Map.copyOf(ACTIVE).forEach((caster, stance) -> {
            if (!caster.isAlive() || caster.isRemoved()) {
                release(caster, false);
            } else if (stance instanceof Guard guard) {
                if (caster.level().getGameTime() >= guard.until()) release(caster, false);
            } else if (caster instanceof ServerPlayer player) {
                var data = MagicData.getPlayerMagicData(player);
                if (!data.isCasting() || !SpellRegistry.CANCER_PINCER.get().getSpellId().equals(data.getCastingSpellId())) {
                    interrupt(caster);
                }
            }
        });
    }

    private static void clear(LivingEntity caster) {
        if (caster.level().isClientSide) return;
        PROTECTED.remove(caster);
        release(caster, false);
    }

    @SubscribeEvent
    public static void leave(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof LivingEntity living) clear(living);
    }

    @SubscribeEvent
    public static void death(LivingDeathEvent event) {
        clear(event.getEntity());
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        clear(event.getEntity());
    }

    @SubscribeEvent
    public static void stop(ServerStoppedEvent event) {
        ACTIVE.clear();
        PROTECTED.clear();
    }
}
