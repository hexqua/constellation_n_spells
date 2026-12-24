package jp.aquafactory.constellationandspells.spell.cancerpincer;

import jp.aquafactory.constellationandspells.registry.EntityRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class CancerPincerClaw extends Entity implements GeoEntity {
    private static final EntityDataAccessor<Boolean> CLOSED = SynchedEntityData.defineId(
            CancerPincerClaw.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation CASTING = RawAnimation.begin().thenPlayAndHold("casting");
    private static final RawAnimation REFLECT = RawAnimation.begin().thenPlayAndHold("reflect");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private LivingEntity caster;
    private boolean locked;
    private long discardAt;

    public CancerPincerClaw(EntityType<? extends CancerPincerClaw> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    static CancerPincerClaw open(LivingEntity caster) {
        var claw = new CancerPincerClaw(EntityRegistry.CANCER_PINCER.get(), caster.level());
        claw.caster = caster;
        claw.moveTo(caster.position(), caster.getYRot(), 0);
        caster.level().addFreshEntity(claw);
        return claw;
    }

    static void strike(LivingEntity caster, Vec3 position) {
        var claw = new CancerPincerClaw(EntityRegistry.CANCER_PINCER.get(), caster.level());
        var delta = caster.position().subtract(position);
        claw.setYRot((float) Math.toDegrees(Math.atan2(-delta.x, delta.z)));
        claw.closeAt(position);
        caster.level().addFreshEntity(claw);
    }

    void lock(LivingEntity owner) {
        locked = true;
        setYRot(owner.getYRot());
    }

    void closeAt(Vec3 position) {
        caster = null;
        setPos(position);
        entityData.set(CLOSED, true);
        discardAt = level().getGameTime() + 10;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (caster == null) {
            if (level().getGameTime() >= discardAt) discard();
        } else if (!caster.isAlive() || caster.level() != level()) {
            discard();
        } else {
            setPos(caster.position());
            if (!locked) setYRot(caster.getYRot());
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.@NotNull Builder builder) {
        builder.define(CLOSED, false);
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag tag) {}

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "claw", 0,
                state -> state.setAndContinue(entityData.get(CLOSED) ? REFLECT : CASTING)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
