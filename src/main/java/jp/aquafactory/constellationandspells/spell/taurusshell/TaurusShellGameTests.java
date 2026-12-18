package jp.aquafactory.constellationandspells.spell.taurusshell;

import com.mojang.authlib.GameProfile;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.capabilities.magic.SyncedSpellData;
import jp.aquafactory.constellationandspells.ConstellationnSpells;
import jp.aquafactory.constellationandspells.registry.EffectRegistry;
import jp.aquafactory.constellationandspells.registry.SpellRegistry;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Objects;
import java.util.UUID;

import static io.redspace.ironsspellbooks.api.registry.SpellRegistry.COUNTERSPELL_SPELL;
import static io.redspace.ironsspellbooks.registries.EntityRegistry.ARCHEVOKER;

@GameTestHolder(ConstellationnSpells.MODID)
@PrefixGameTestTemplate(false)
@SuppressWarnings("unused") // GameTest がアノテーションから探索する。
public final class TaurusShellGameTests {
    private TaurusShellGameTests() {}

    @GameTest(template = "gametest/basic_floor")
    public static void usesIncomingDamageAndProtectsForTwentyTicksAfterBreaking(GameTestHelper helper) {
        var target = helper.spawn(EntityType.ZOMBIE, new BlockPos(2, 2, 2));
        target.setNoAi(true);
        target.setItemSlot(EquipmentSlot.HEAD, Items.IRON_HELMET.getDefaultInstance());
        target.setItemSlot(EquipmentSlot.CHEST, Items.IRON_CHESTPLATE.getDefaultInstance());
        var source = target.damageSources().generic();
        float health = target.getHealth();
        cast(target, 1);
        target.hurt(source, 5.5f);
        helper.assertTrue(target.getHealth() == health && state(target).remaining() == 14.5f,
                "The shell must spend the fractional incoming damage before armor");

        helper.runAfterDelay(20, () -> {
            target.hurt(source, 100);
            helper.assertTrue(target.getHealth() == health && state(target).remaining() == 0,
                    "The breaking hit must have no carry-through damage");
        });
        helper.runAfterDelay(39, () -> {
            target.hurt(source, 100);
            helper.assertTrue(target.getHealth() == health && state(target).remaining() == 0,
                    "Follow-up damage at tick nineteen must still be blocked after the shell breaks");
        });
        helper.runAfterDelay(40, () -> {
            target.hurt(source, 4);
            helper.assertTrue(target.getHealth() < health, "Follow-up damage must pass at tick twenty");
        });
        helper.runAfterDelay(41, () -> {
            helper.assertTrue(!target.hasEffect(EffectRegistry.TAURUS_SHELL) && state(target) == null,
                    "A broken shell and its saved state must expire after the protection");
            helper.succeed();
        });
    }

    @GameTest(template = "gametest/basic_floor")
    public static void weakerRecastReplacesStateAndSurvivesSaveLoad(GameTestHelper helper) {
        var target = helper.spawn(EntityType.COW, new BlockPos(2, 2, 2));
        cast(target, 4);
        target.hurt(target.damageSources().generic(), 7);
        long protectedUntil = state(target).protectedUntil();
        target.forceAddEffect(new MobEffectInstance(EffectRegistry.TAURUS_SHELL, 3000), target);
        cast(target, 1);
        helper.assertTrue(state(target).maximum() == 20 && state(target).remaining() == 20
                        && state(target).protectedUntil() == protectedUntil
                        && Objects.requireNonNull(target.getEffect(EffectRegistry.TAURUS_SHELL)).getDuration() == 2400,
                "A weaker recast must replace the previous shield and duration without restarting protection");

        var restored = Objects.requireNonNull(EntityType.COW.create(helper.getLevel()));
        restored.load(target.saveWithoutId(new CompoundTag()));
        helper.assertTrue(restored.hasEffect(EffectRegistry.TAURUS_SHELL) && state(target).equals(state(restored)),
                "Saving and loading must restore the effect and shield state");
        restored.hurt(restored.damageSources().generic(), 5);
        helper.assertTrue(state(restored).remaining() == 20 && restored.getHealth() == restored.getMaxHealth(),
                "Loaded protection must still block a follow-up hit without consuming durability");
        helper.succeed();
    }

    @GameTest(template = "gametest/basic_floor")
    public static void shellPrecedesLongCastInterruption(GameTestHelper helper) {
        var player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "taurus_cast"));
        player.setPos(helper.absolutePos(new BlockPos(2, 2, 2)).getCenter());
        // FakePlayer は tick しないため、Iron's Spellbooks が初期値を毒の時刻と見なさないようにする。
        player.tickCount = 2;
        var data = MagicData.getPlayerMagicData(player);
        data.setServerPlayer(player);
        data.setSyncedData(new SyncedSpellData(player));
        cast(player, 1);
        data.initiateCast(SpellRegistry.TAURUS_SHELL.get(), 1, 70, CastSource.SPELLBOOK, "mainhand");

        // FakePlayer は hurt の無敵判定を通過しないので、詠唱中断との順序はイベントで検証する。
        var damage = player.damageSources().generic();
        var blocked = NeoForge.EVENT_BUS.post(new LivingIncomingDamageEvent(player, new DamageContainer(damage, 2)));
        helper.assertTrue(blocked.isCanceled() && data.isCasting() && state(player).remaining() == 18,
                "Shielded damage must not interrupt a long cast");
        player.removeEffect(EffectRegistry.TAURUS_SHELL);
        NeoForge.EVENT_BUS.post(new LivingIncomingDamageEvent(player, new DamageContainer(damage, 2)));
        helper.assertTrue(!data.isCasting(), "Unshielded damage must still interrupt a long cast");
        helper.succeed();
    }

    @GameTest(template = "gametest/basic_floor")
    public static void voidExceptionDoesNotProtectAgainstOtherBypassDamage(GameTestHelper helper) {
        var target = helper.spawn(EntityType.COW, new BlockPos(2, 2, 2));
        cast(target, 1);
        float health = target.getHealth();
        target.hurt(target.damageSources().fellOutOfWorld(), 3);
        helper.assertTrue(state(target).remaining() == 17 && target.getHealth() == health,
                "Void damage must be blocked even though it bypasses invulnerability");
        target.hurt(target.damageSources().genericKill(), 3);
        helper.assertTrue(target.getHealth() < health && state(target).remaining() == 17,
                "Other invulnerability-bypassing damage must pass through the active protection");
        helper.succeed();
    }

    @GameTest(template = "gametest/basic_floor")
    public static void counterspellRemovesEffectAndRemainingProtection(GameTestHelper helper) {
        var target = helper.spawn(ARCHEVOKER.get(), new BlockPos(3, 2, 2));
        target.setNoAi(true);
        var dispeller = helper.spawn(EntityType.VILLAGER, new BlockPos(1, 2, 2));
        dispeller.setNoAi(true);
        cast(target, 1);
        target.hurt(target.damageSources().generic(), 3);
        dispeller.lookAt(EntityAnchorArgument.Anchor.EYES, target.getBoundingBox().getCenter());

        COUNTERSPELL_SPELL.get()
                .onCast(helper.getLevel(), 1, dispeller, CastSource.SPELLBOOK, MagicData.getPlayerMagicData(dispeller));
        helper.assertTrue(!target.hasEffect(EffectRegistry.TAURUS_SHELL) && state(target) == null,
                "Counterspell must remove both the shell effect and its saved data");
        helper.assertTrue(target.hurt(target.damageSources().generic(), 2),
                "A dispelled shell must not keep its follow-up protection");
        helper.succeed();
    }

    private static void cast(LivingEntity entity, int spellLevel) {
        SpellRegistry.TAURUS_SHELL.get().onCast(entity.level(), spellLevel, entity, CastSource.SPELLBOOK,
                MagicData.getPlayerMagicData(entity));
    }

    private static TaurusShellState state(LivingEntity entity) {
        return entity.getExistingDataOrNull(TaurusShellState.TYPE);
    }
}
