package jp.aquafactory.constellationandspells.spell.cancerpincer;

import com.mojang.authlib.GameProfile;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.capabilities.magic.SummonManager;
import io.redspace.ironsspellbooks.capabilities.magic.SyncedSpellData;
import io.redspace.ironsspellbooks.registries.EntityRegistry;
import jp.aquafactory.constellationandspells.ConstellationnSpells;
import jp.aquafactory.constellationandspells.registry.SpellRegistry;
import jp.aquafactory.constellationandspells.spell.taurusshell.TaurusShellState;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder(ConstellationnSpells.MODID)
@PrefixGameTestTemplate(false)
@SuppressWarnings("unused")
public final class CancerPincerGameTests {
    private CancerPincerGameTests() {}

    private static Cow cow(GameTestHelper helper, int z) {
        var cow = helper.spawn(EntityType.COW, new BlockPos(2, 2, z));
        cow.setNoAi(true);
        cow.setYRot(0);
        return cow;
    }

    @GameTest(template = "gametest/basic_floor")
    public static void mobCompletionRestoresOnlyUnfinishedCasts(GameTestHelper helper) {
        var caster = cow(helper, 2);
        var spell = SpellRegistry.CANCER_PINCER.get();
        var data = MagicData.getPlayerMagicData(caster);
        caster.setDeltaMovement(0, -1, 0);
        caster.fallDistance = 7;
        spell.onServerPreCast(caster.level(), 1, caster, data);
        spell.onServerCastComplete(caster.level(), 1, caster, data, false);
        helper.assertTrue(caster.getDeltaMovement().y == -1 && caster.fallDistance == 7,
                "An interrupted mob cast must resume falling");
        spell.onServerPreCast(caster.level(), 1, caster, data);
        cast(caster);
        spell.onServerCastComplete(caster.level(), 1, caster, data, false);
        helper.assertTrue(CancerPincerRuntime.frozen(caster), "Normal completion must retain the guard");
        caster.hurt(caster.damageSources().generic(), 2);
        helper.assertTrue(caster.fallDistance == 0 && caster.getDeltaMovement().equals(Vec3.ZERO),
                "A completed cast must discard the original movement");
        helper.succeed();
    }

    @GameTest(template = "gametest/basic_floor")
    public static void summonChainAndMissingOwner(GameTestHelper helper) {
        var caster = cow(helper, 1);
        var owner = cow(helper, 2);
        var skeleton = helper.spawn(EntityRegistry.SUMMONED_SKELETON.get(), new BlockPos(2, 2, 3));
        var arrow = helper.spawn(EntityType.ARROW, new BlockPos(2, 2, 3));
        arrow.setOwner(skeleton);
        var source = caster.damageSources().arrow(arrow, skeleton);
        try {
            SummonManager.setOwner(skeleton, owner);
            helper.assertTrue(CancerPincerRetaliation.resolve(caster, source) == owner,
                    "Arrows fired by a summon must resolve to its owner");
            owner.discard();
            helper.assertTrue(CancerPincerRetaliation.resolve(caster, source) == skeleton,
                    "Unloaded owners must fall back to the summon");
            SummonManager.setOwner(skeleton, caster);
            helper.assertTrue(CancerPincerRetaliation.resolve(caster, source) == null,
                    "Self-owned summons must not be used as fallback targets");
        } finally {
            SummonManager.removeSummon(skeleton);
        }
        helper.succeed();
    }

    @GameTest(template = "gametest/basic_floor")
    public static void lethalRetaliationLeavesBothClaws(GameTestHelper helper) {
        var caster = cow(helper, 1);
        var attacker = cow(helper, 3);
        var area = caster.getBoundingBox().inflate(2.5);
        cast(caster);
        caster.hurt(caster.damageSources().mobAttack(attacker), 100);
        helper.assertTrue(!attacker.isAlive()
                && helper.getLevel().getEntitiesOfClass(CancerPincerClaw.class, area).size() == 2,
                "Lethal retaliation must animate at both positions");
        helper.runAfterDelay(11, () -> {
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(CancerPincerClaw.class, area).isEmpty(),
                    "Both claws must expire after closing");
            helper.succeed();
        });
    }

    @GameTest(template = "gametest/basic_floor")
    public static void rejectedStrikeOnlyClosesDefenderClaw(GameTestHelper helper) {
        var caster = cow(helper, 1);
        var attacker = cow(helper, 3);
        attacker.setInvulnerable(true);
        cast(caster);
        caster.hurt(caster.damageSources().mobAttack(attacker), 4);
        helper.assertTrue(CancerPincerRuntime.protectedNow(caster)
                && helper.getLevel().getEntitiesOfClass(CancerPincerClaw.class, caster.getBoundingBox().inflate(3)).size() == 1,
                "A rejected strike must not create a second claw");
        helper.succeed();
    }

    @GameTest(template = "gametest/basic_floor")
    public static void cancellationAndRemovalClearMotion(GameTestHelper helper) {
        var caster = cow(helper, 2);
        var spell = SpellRegistry.CANCER_PINCER.get();
        var data = MagicData.getPlayerMagicData(caster);
        var position = caster.position();
        caster.setDeltaMovement(1, -1, 0);
        spell.onServerPreCast(caster.level(), 1, caster, data);
        caster.travel(new Vec3(0, 0, 1));
        helper.assertTrue(position.equals(caster.position()) && caster.getDeltaMovement().equals(Vec3.ZERO),
                "Travel and gravity must not move a casting entity");
        spell.onServerCastComplete(caster.level(), 1, caster, data, true);
        helper.assertTrue(caster.getDeltaMovement().equals(new Vec3(1, -1, 0)),
                "Manual cancellation must restore the initial velocity");
        cast(caster);
        caster.discard();
        helper.assertTrue(!CancerPincerRuntime.frozen(caster), "Removal must release the caster");
        helper.succeed();
    }

    private static void cast(LivingEntity caster) {
        SpellRegistry.CANCER_PINCER.get().onCast(caster.level(), 1, caster, CastSource.SPELLBOOK,
                MagicData.getPlayerMagicData(caster));
    }

    @GameTest(template = "gametest/basic_floor")
    public static void interruptionRestoresFall(GameTestHelper helper) {
        var player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "pincer_cast"));
        player.setPos(helper.absolutePos(new BlockPos(2, 2, 2)).getCenter());
        player.tickCount = 2;
        var spell = SpellRegistry.CANCER_PINCER.get();
        var data = MagicData.getPlayerMagicData(player);
        data.setServerPlayer(player);
        data.setSyncedData(new SyncedSpellData(player));
        var velocity = new Vec3(0.25, -1, 0);
        player.setDeltaMovement(velocity);
        player.fallDistance = 12;
        data.initiateCast(spell, 1, 10, CastSource.SPELLBOOK, "mainhand");
        spell.onServerPreCast(player.level(), 1, player, data);
        helper.assertTrue(player.getDeltaMovement().equals(Vec3.ZERO) && CancerPincerRuntime.frozen(player),
                "Casting must stop falling immediately");
        var hit = NeoForge.EVENT_BUS.post(new LivingIncomingDamageEvent(player,
                new DamageContainer(player.damageSources().generic(), 2)));
        helper.assertTrue(!hit.isCanceled() && !data.isCasting() && !CancerPincerRuntime.frozen(player),
                "Ordinary incoming damage must interrupt the unprotected cast");
        helper.assertTrue(player.getDeltaMovement().equals(velocity) && player.fallDistance == 12,
                "Interruption must restore velocity and accumulated fall distance");
        helper.succeed();
    }

    @GameTest(template = "gametest/basic_floor")
    public static void horizontalArcIsLocked(GameTestHelper helper) {
        for (int angle : new int[]{-101, -100, 100, 101}) {
            var defender = cow(helper, 2);
            var attacker = cow(helper, 3);
            attacker.setPos(defender.position().add(Vec3.directionFromRotation(0, angle)).add(0, 2, 0));
            cast(defender);
            defender.setYRot(180);
            defender.hurt(defender.damageSources().mobAttack(attacker), 2);
            helper.assertTrue((defender.getHealth() == defender.getMaxHealth()) == (Math.abs(angle) == 100),
                    "Incorrect horizontal guard boundary at " + angle);
            helper.assertTrue(!CancerPincerRuntime.frozen(defender), "Both outcomes must release the caster");
        }
        helper.succeed();
    }

    @GameTest(template = "gametest/basic_floor")
    public static void guardAndProtectionHaveIndependentDeadlines(GameTestHelper helper) {
        var caster = cow(helper, 2);
        var expired = cow(helper, 3);
        cast(caster);
        cast(expired);
        caster.hurt(caster.damageSources().cactus(), 1);
        helper.assertTrue(caster.getHealth() == 9 && CancerPincerRuntime.frozen(caster),
                "Environmental damage must leave the guard available");
        helper.runAfterDelay(19, () -> {
            caster.hurt(caster.damageSources().generic(), 3);
            helper.assertTrue(caster.getHealth() == 9 && !CancerPincerRuntime.frozen(caster),
                    "A directionless hit must consume the last guard tick");
        });
        helper.runAfterDelay(20, () -> {
            expired.hurt(expired.damageSources().generic(), 2);
            helper.assertTrue(expired.getHealth() == 8, "The guard must expire after twenty ticks");
        });
        helper.runAfterDelay(38, () -> {
            caster.hurt(caster.damageSources().cactus(), 2);
            helper.assertTrue(caster.getHealth() == 9, "Protection must cover environmental hits for 20 ticks");
        });
        helper.runAfterDelay(39, () -> {
            caster.hurt(caster.damageSources().generic(), 2);
            helper.assertTrue(caster.getHealth() == 7, "Protection must expire relative to the parry");
            helper.succeed();
        });
    }

    @GameTest(template = "gametest/basic_floor")
    public static void voidAndBypass(GameTestHelper helper) {
        var caster = cow(helper, 2);
        cast(caster);
        caster.hurt(caster.damageSources().fellOutOfWorld(), 3);
        helper.assertTrue(caster.getHealth() == 10 && CancerPincerRuntime.protectedNow(caster),
                "Void must trigger protection");
        caster.hurt(caster.damageSources().genericKill(), 2);
        helper.assertTrue(caster.getHealth() == 8, "Other bypass damage must penetrate protection");
        helper.succeed();
    }

    @GameTest(template = "gametest/basic_floor")
    public static void pincerPrecedesShell(GameTestHelper helper) {
        var front = cow(helper, 3);
        var back = cow(helper, 1);
        for (var caster : new Cow[]{front, back}) {
            SpellRegistry.TAURUS_SHELL.get().onCast(caster.level(), 1, caster, CastSource.SPELLBOOK,
                    MagicData.getPlayerMagicData(caster));
            cast(caster);
        }
        var attacker = cow(helper, 2);
        front.hurt(front.damageSources().mobAttack(attacker), 3);
        back.hurt(back.damageSources().mobAttack(attacker), 3);
        helper.assertTrue(front.getData(TaurusShellState.TYPE).remaining() == 17 && front.getHealth() == 10,
                "Rear attacks must fall through to Taurus Shell");
        helper.assertTrue(back.getData(TaurusShellState.TYPE).remaining() == 20 && !attacker.isAlive(),
                "Successful parries must retaliate before shell durability is spent");
        helper.succeed();
    }

    @GameTest(template = "gametest/basic_floor")
    public static void retaliationCanBeParriedOnce(GameTestHelper helper) {
        var first = cow(helper, 1);
        var second = cow(helper, 3);
        second.setYRot(180);
        cast(first);
        cast(second);
        first.hurt(first.damageSources().mobAttack(second), 30);
        helper.assertTrue(CancerPincerRuntime.protectedNow(first) && CancerPincerRuntime.protectedNow(second)
                && first.getHealth() == 10 && second.getHealth() == 10, "Counter-parry must terminate in protection");
        helper.succeed();
    }

    @GameTest(template = "gametest/basic_floor")
    public static void projectileDirectionAndOwnership(GameTestHelper helper) {
        var caster = cow(helper, 2);
        var shooter = cow(helper, 1);
        var arrow = helper.spawn(EntityType.ARROW, new BlockPos(2, 2, 3));
        arrow.setOwner(shooter);
        arrow.setDeltaMovement(0, 0, -1);
        CancerPincerRuntime.guard(caster, 1, 1.5f);
        caster.hurt(caster.damageSources().arrow(arrow, shooter), 4);
        helper.assertTrue(caster.getHealth() == 10 && shooter.getHealth() == 3,
                "Flight direction must determine the parry while damage goes to the shooter");
        arrow.setOwner(caster);
        helper.assertTrue(CancerPincerRetaliation.resolve(caster, caster.damageSources().arrow(arrow, caster)) == null,
                "Self-owned projectiles must never retaliate against the caster");
        helper.succeed();
    }
}
