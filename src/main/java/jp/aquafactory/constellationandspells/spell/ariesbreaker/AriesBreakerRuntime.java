package jp.aquafactory.constellationandspells.spell.ariesbreaker;

import io.redspace.ironsspellbooks.damage.DamageSources;
import jp.aquafactory.constellationandspells.ConstellationnSpells;
import jp.aquafactory.constellationandspells.magic.SpellDamageWithoutKnockback;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@EventBusSubscriber(modid = ConstellationnSpells.MODID)
public final class AriesBreakerRuntime {
    private static final int INPUT_MAX_AGE = 10;
    private static final int HIT_PROTECTION_TICKS = 10;
    private static final int WALL_IMPACT_TICKS = 10;
    private static final double HORIZONTAL_KNOCKBACK = 2.0;
    private static final double UPWARD_KNOCKBACK = 0.45;
    private static final double HIT_MARGIN = 0.25;
    private static final Map<ServerPlayer, MovementInput> INPUTS = new HashMap<>();
    private static final Map<ServerPlayer, Dash> DASHES = new HashMap<>();
    private static final Map<ServerPlayer, Long> HIT_PROTECTION = new HashMap<>();
    private static final Map<LivingEntity, WallImpact> WALL_IMPACTS = new HashMap<>();

    private AriesBreakerRuntime() {}

    static void updateInput(ServerPlayer player, AriesBreakerInputPayload payload) {
        if (!Float.isFinite(payload.forward()) || !Float.isFinite(payload.strafe())) return;
        var direction = new Vec3(Mth.clamp(payload.strafe(), -1, 1), 0, Mth.clamp(payload.forward(), -1, 1));
        INPUTS.put(player, new MovementInput(direction, player.serverLevel(), player.serverLevel().getGameTime()));
    }

    static boolean canStart(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.isPassenger() && !player.isVehicle() && !player.isSleeping();
    }

    public static boolean isDashing(ServerPlayer player) {
        return DASHES.containsKey(player);
    }

    static void start(ServerPlayer player, AriesBreakerSpell spell, float damage, float impactDamage) {
        var level = player.serverLevel();
        var input = INPUTS.get(player);
        Vec3 direction = input != null && input.level == level
                && level.getGameTime() - input.tick <= INPUT_MAX_AGE ? input.direction : Vec3.ZERO;
        if (direction.lengthSqr() < 1e-6) direction = new Vec3(0, 0, 1);
        direction = direction.normalize().yRot(-player.getYRot() * Mth.DEG_TO_RAD);
        DASHES.put(player, new Dash(level, direction, spell, damage, impactDamage, player.position()));
        AriesBreakerMovement.move(player, Vec3.ZERO);
        syncMotion(player, direction);
    }

    @SubscribeEvent
    public static void serverTick(ServerTickEvent.Post event) {
        // 接続側の通常プレイヤー tick が位置を復元した後に、突進の位置を確定する。
        HIT_PROTECTION.entrySet().removeIf(entry -> entry.getKey().serverLevel().getGameTime() >= entry.getValue());
        for (var entry : new ArrayList<>(WALL_IMPACTS.entrySet())) tickWallImpact(entry.getKey(), entry.getValue());
        for (var entry : new ArrayList<>(DASHES.entrySet())) tickDash(entry.getKey(), entry.getValue());
    }

    private static void tickDash(ServerPlayer player, Dash dash) {
        if (player.serverLevel() != dash.level || !canStart(player) || player.position().distanceToSqr(dash.position) > 1e-6) {
            stop(player, false);
            return;
        }

        var requested = dash.direction.scale(AriesBreakerMovement.STEP);
        var allowed = AriesBreakerMovement.clip(player, requested);
        var contact = allowed.lengthSqr() > 0 ? firstContact(player, allowed) : null;
        var movement = contact == null ? allowed : allowed.scale(contact.fraction);
        var previousPosition = dash.position;
        var expectedPosition = previousPosition.add(movement);
        AriesBreakerMovement.move(player, movement);
        dash.position = player.position();
        if (!(player instanceof FakePlayer)) {
            // バニラの次の移動パケットは、突進後の位置を基準に処理する必要がある。
            player.connection.resetPosition();
            dash.level.getChunkSource().move(player);
        }
        AriesBreakerEffects.trail(dash.level, player, previousPosition, dash.direction);

        if (expectedPosition.distanceToSqr(dash.position) > 1e-8) {
            // 足場や別の当たり判定に阻まれたときは、実際に届いた位置までで止める。
            stop(player, true);
        } else if (contact != null) {
            var target = contact.target;
            // 反撃ダメージが同期的に発生しても、直撃の判定が終わるまでは突進中の無敵を維持する。
            try {
                boolean damaged = SpellDamageWithoutKnockback.apply(target, dash.damage, dash.spell.getDamageSource(player));
                if (damaged && player.isAlive() && player.serverLevel() == dash.level) {
                    AriesBreakerEffects.hit(dash.level, player, dash.direction);
                    HIT_PROTECTION.put(player, dash.level.getGameTime() + HIT_PROTECTION_TICKS);
                    if (target.isAlive() && target.level() == dash.level) launch(player, dash, target);
                }
            } finally {
                stop(player, true);
            }
        } else if (allowed.distanceToSqr(requested) > 1e-10) {
            var blocked = requested.subtract(allowed);
            if (dash.level.getBlockCollisions(player, player.getBoundingBox().expandTowards(blocked)).iterator().hasNext()) {
                AriesBreakerEffects.wallImpact(dash.level, player, blocked, false);
            }
            stop(player, true);
        } else if (--dash.remaining == 0) {
            stop(player, true);
        }
    }

    private static Contact firstContact(ServerPlayer player, Vec3 movement) {
        var box = player.getBoundingBox();
        var start = box.getCenter();
        var end = start.add(movement);
        double width = box.getXsize() * 0.5 + HIT_MARGIN;
        double height = box.getYsize() * 0.5;
        double length = movement.length();
        Contact nearest = null;

        for (var target : player.serverLevel().getEntitiesOfClass(LivingEntity.class,
                box.expandTowards(movement).inflate(HIT_MARGIN, 0, HIT_MARGIN), target -> canHit(player, target))) {
            var targetBox = target.getBoundingBox().inflate(width, height, width);
            var point = targetBox.contains(start) ? start : targetBox.clip(start, end).orElse(null);
            if (point == null) continue;
            double fraction = start.distanceTo(point) / length;
            if (nearest != null && (fraction > nearest.fraction
                    || (fraction == nearest.fraction && target.getId() >= nearest.target.getId()))) continue;

            // 幅を広げた命中判定が角をかすめても、壁越しに押し出さない。
            var sight = player.level().clip(new ClipContext(point, target.getBoundingBox().getCenter(),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            if (sight.getType() == HitResult.Type.MISS) nearest = new Contact(target, fraction);
        }
        return nearest;
    }

    private static boolean canHit(ServerPlayer player, LivingEntity target) {
        return player != target && target.isAlive() && target.isPickable() && !target.isSpectator()
                && !DamageSources.isFriendlyFireBetween(player, target);
    }

    private static void launch(ServerPlayer player, Dash dash, LivingEntity target) {
        var velocity = dash.direction.scale(HORIZONTAL_KNOCKBACK).add(0, UPWARD_KNOCKBACK, 0);
        target.setDeltaMovement(velocity);
        target.hurtMarked = true;
        WALL_IMPACTS.put(target, new WallImpact(player, dash,
                dash.level.getGameTime() + WALL_IMPACT_TICKS, target.tickCount, velocity, target.getBoundingBox()));
    }

    private static void tickWallImpact(LivingEntity target, WallImpact impact) {
        var dash = impact.dash;
        var player = impact.player;
        if (!target.isAlive() || target.level() != dash.level || !player.isAlive()
                || player.serverLevel() != dash.level || dash.level.getGameTime() > impact.expires) {
            WALL_IMPACTS.remove(target);
            return;
        }
        if (target.tickCount == impact.lastTick) return;

        var incoming = impact.incoming;
        var startBox = impact.startBox;
        if (target.horizontalCollision && incoming.horizontalDistance() > 0.1 && incoming.dot(dash.direction) > 0
                && target.level().getBlockCollisions(target, startBox.expandTowards(incoming)).iterator().hasNext()) {
            // 真正面から当たると vanilla が水平速度を消すため、衝突前の速度で Gust の閾値を判定する。
            // 浮き上がりを含む移動を、衝突した tick の開始位置から調べる。
            var allowed = Entity.collideBoundingBox(target, incoming, startBox, dash.level, List.of());
            var blocked = incoming.subtract(allowed);
            if (blocked.dot(dash.direction) > 1e-4) {
                WALL_IMPACTS.remove(target);
                AriesBreakerEffects.wallImpact(dash.level, target, blocked, true);
                dash.level.playSound(null, target, SoundEvents.HOSTILE_BIG_FALL, target.getSoundSource(), 2, 1.5f);
                SpellDamageWithoutKnockback.apply(target, dash.impactDamage, dash.spell.getDamageSource(player));
                return;
            }
        }
        impact.incoming = target.getDeltaMovement();
        impact.startBox = target.getBoundingBox();
        impact.lastTick = target.tickCount;
    }

    private static void stop(ServerPlayer player, boolean correctPosition) {
        if (DASHES.remove(player) == null) return;
        player.setDeltaMovement(Vec3.ZERO);
        syncMotion(player, Vec3.ZERO);
        if (correctPosition && !(player instanceof FakePlayer)) {
            // 表示側の先行移動は補正するが、突進中に操作した視点は戻さない。
            player.connection.teleport(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot(),
                    Set.of(RelativeMovement.X_ROT, RelativeMovement.Y_ROT));
        }
    }

    private static void syncMotion(ServerPlayer player, Vec3 direction) {
        if (!(player instanceof FakePlayer)) PacketDistributor.sendToPlayer(player, new AriesBreakerMotionPayload(direction));
    }

    @SubscribeEvent
    public static void protect(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && (isDashing(player) || player.serverLevel().getGameTime() < HIT_PROTECTION.getOrDefault(player, Long.MIN_VALUE))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void entityLeft(EntityLeaveLevelEvent event) {
        clear(event.getEntity());
    }

    @SubscribeEvent
    public static void playerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        clear(event.getEntity());
    }

    @SubscribeEvent
    public static void playerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        clear(event.getEntity());
    }

    @SubscribeEvent
    public static void entityDied(LivingDeathEvent event) {
        if (!event.isCanceled()) clear(event.getEntity());
    }

    private static void clear(Entity entity) {
        if (!(entity instanceof LivingEntity living) || entity.level().isClientSide()) return;
        WALL_IMPACTS.remove(living);
        if (living instanceof ServerPlayer player) {
            INPUTS.remove(player);
            DASHES.remove(player);
            HIT_PROTECTION.remove(player);
            WALL_IMPACTS.values().removeIf(impact -> impact.player == player);
        }
    }

    private record MovementInput(Vec3 direction, ServerLevel level, long tick) {}

    private record Contact(LivingEntity target, double fraction) {}

    private static final class Dash {
        final ServerLevel level;
        final Vec3 direction;
        final AriesBreakerSpell spell;
        final float damage;
        final float impactDamage;
        Vec3 position;
        int remaining = AriesBreakerMovement.DURATION;

        Dash(ServerLevel level, Vec3 direction, AriesBreakerSpell spell, float damage, float impactDamage, Vec3 position) {
            this.level = level;
            this.direction = direction;
            this.spell = spell;
            this.damage = damage;
            this.impactDamage = impactDamage;
            this.position = position;
        }
    }

    private static final class WallImpact {
        final ServerPlayer player;
        final Dash dash;
        final long expires;
        int lastTick;
        Vec3 incoming;
        AABB startBox;

        WallImpact(ServerPlayer player, Dash dash, long expires, int lastTick, Vec3 incoming, AABB startBox) {
            this.player = player;
            this.dash = dash;
            this.expires = expires;
            this.lastTick = lastTick;
            this.incoming = incoming;
            this.startBox = startBox;
        }
    }
}
