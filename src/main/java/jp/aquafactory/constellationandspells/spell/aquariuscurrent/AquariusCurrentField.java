package jp.aquafactory.constellationandspells.spell.aquariuscurrent;

import io.redspace.ironsspellbooks.entity.mobs.IMagicSummon;
import jp.aquafactory.constellationandspells.registry.EffectRegistry;
import jp.aquafactory.constellationandspells.registry.EntityRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

public final class AquariusCurrentField extends Entity {
    public static final int DEPLOYMENT_TICKS = 20;
    private static final int PULSE_INTERVAL = 5;
    private static final int BLESSING_TICKS = 60;
    private static final EntityDataAccessor<Float> WIDTH =
            SynchedEntityData.defineId(AquariusCurrentField.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> LENGTH =
            SynchedEntityData.defineId(AquariusCurrentField.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> YAW =
            SynchedEntityData.defineId(AquariusCurrentField.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Long> STARTED =
            SynchedEntityData.defineId(AquariusCurrentField.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> DURATION =
            SynchedEntityData.defineId(AquariusCurrentField.class, EntityDataSerializers.INT);

    private LivingEntity caster;
    private int amplifier;

    public AquariusCurrentField(EntityType<? extends AquariusCurrentField> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    static void place(ServerLevel level, LivingEntity caster, float width, float length, int duration, int spellLevel) {
        float yaw = caster.getYHeadRot();
        var field = new AquariusCurrentField(EntityRegistry.AQUARIUS_CURRENT.get(), level);
        field.setPos(caster.position().add(horizontalDirection(yaw)));
        if (!level.isPositionEntityTicking(field.blockPosition())) {
            return;
        }

        field.caster = caster;
        field.amplifier = Math.clamp(spellLevel, 1, 4) - 1;
        field.entityData.set(WIDTH, width);
        field.entityData.set(LENGTH, length);
        field.entityData.set(YAW, yaw);
        field.entityData.set(STARTED, level.getGameTime());
        field.entityData.set(DURATION, duration);
        level.addFreshEntity(field);
    }

    public AquariusCurrentArea area() {
        return new AquariusCurrentArea(position(), horizontalDirection(entityData.get(YAW)),
                entityData.get(WIDTH), entityData.get(LENGTH));
    }

    private static Vec3 horizontalDirection(float yaw) {
        return Vec3.directionFromRotation(0, yaw).normalize();
    }

    public long age() {
        return level().getGameTime() - entityData.get(STARTED);
    }

    public int duration() {
        return entityData.get(DURATION);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        builder.define(WIDTH, 1f);
        builder.define(LENGTH, 16f);
        builder.define(YAW, 0f);
        builder.define(STARTED, 0L);
        builder.define(DURATION, 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) {
            return;
        }

        long elapsed = age();
        if (caster == null || !caster.isAlive() || caster.isRemoved() || caster.level() != server
                || elapsed >= duration()) {
            discard();
            return;
        }
        if (elapsed < DEPLOYMENT_TICKS || (elapsed - DEPLOYMENT_TICKS) % PULSE_INTERVAL != 0) {
            return;
        }

        var area = area();
        var bounds = area.bounds();
        for (var target : server.getEntitiesOfClass(LivingEntity.class, bounds,
                entity -> entity.isAlive() && !entity.isSpectator())) {
            if (area.intersects(bounds, target.getBoundingBox()) && canBless(target)) {
                refreshBlessing(target);
            }
        }
    }

    private boolean canBless(LivingEntity target) {
        if (target == caster || target instanceof Player) {
            return isAlliedPlayerOrCaster(target);
        }
        if (target instanceof IMagicSummon summon) {
            return isAlliedPlayerOrCaster(summon.getSummoner());
        }
        return target instanceof OwnableEntity pet && isAlliedPlayerOrCaster(pet.getOwner());
    }

    private boolean isAlliedPlayerOrCaster(Entity entity) {
        if (entity == caster) {
            return true;
        }
        var team = caster.getTeam();
        return entity instanceof Player player && team != null && !team.isAllowFriendlyFire()
                && team.isAlliedTo(player.getTeam());
    }

    private void refreshBlessing(LivingEntity target) {
        var existing = target.getEffect(EffectRegistry.AQUARIUS_BLESSING);
        // 重なる水路では通常の効果更新に任せ、強い祝福が切れたら残っている弱い祝福に戻す。
        if (existing == null || existing.getAmplifier() != amplifier
                || existing.getDuration() <= BLESSING_TICKS - PULSE_INTERVAL) {
            target.addEffect(new MobEffectInstance(EffectRegistry.AQUARIUS_BLESSING, BLESSING_TICKS, amplifier,
                    false, false, true), caster);
        }
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag tag) {}
}
