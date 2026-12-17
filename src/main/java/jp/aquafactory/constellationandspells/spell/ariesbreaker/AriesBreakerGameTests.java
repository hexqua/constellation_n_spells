package jp.aquafactory.constellationandspells.spell.ariesbreaker;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import jp.aquafactory.constellationandspells.ConstellationnSpells;
import jp.aquafactory.constellationandspells.registry.SpellRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder(ConstellationnSpells.MODID)
@PrefixGameTestTemplate(false)
@SuppressWarnings("unused") // GameTest がアノテーションから探索する。
public final class AriesBreakerGameTests {
    private AriesBreakerGameTests() {}

    @GameTest(template = "gametest/basic_floor", timeoutTicks = 30)
    public static void diagonalAirDashRejectsRecastUntilItStops(GameTestHelper helper) {
        var caster = caster(helper, new Vec3(1.5, 10, 1.5));
        var start = caster.position();
        var spell = SpellRegistry.ARIES_BREAKER.get();
        var magic = MagicData.getPlayerMagicData(caster);
        AriesBreakerRuntime.updateInput(caster, new AriesBreakerInputPayload(30, 1));
        AriesBreakerRuntime.updateInput(caster, new AriesBreakerInputPayload(Float.NaN, -1));
        spell.castSpell(helper.getLevel(), 4, caster, CastSource.SPELLBOOK, true);
        var recasts = magic.getPlayerRecasts();
        int remaining = recasts.getRemainingRecastsForSpell(spell);
        helper.assertTrue(remaining > 0 && blockedDamage(caster), "The first cast must enable recasts and protect the caster");

        helper.runAfterDelay(3, () -> {
            var result = spell.canBeCastedBy(4, CastSource.SPELLBOOK, magic, caster);
            helper.assertTrue(!result.isSuccess() && Component.translatable("ui.constellationandspells.during_dash").withStyle(ChatFormatting.RED).equals(result.message),
                    "A dash in progress must return the translated cast failure");
            helper.assertTrue(!spell.attemptInitiateCast(ItemStack.EMPTY, 4, helper.getLevel(), caster, CastSource.SPELLBOOK, true, ""),
                    "The usual cast entry point must reject a recast while moving");
            helper.assertTrue(recasts.getRemainingRecastsForSpell(spell) == remaining, "Rejected casts must preserve the recast count");
        });

        helper.runAfterDelay(9, () -> {
            var expected = start.add(8 / Math.sqrt(2), 0, 8 / Math.sqrt(2));
            helper.assertTrue(caster.position().distanceTo(expected) < 0.01 && caster.getDeltaMovement().equals(Vec3.ZERO),
                    "A diagonal dash must travel eight horizontal blocks without falling or retaining velocity");
            helper.assertTrue(!blockedDamage(caster), "An empty dash must lose protection when it stops");
            helper.assertTrue(spell.attemptInitiateCast(ItemStack.EMPTY, 4, helper.getLevel(), caster, CastSource.SPELLBOOK, true, ""),
                    "The usual cast entry point must accept a recast after the dash ends");
            helper.succeed();
        });
    }

    @GameTest(template = "gametest/basic_floor", timeoutTicks = 35)
    public static void firstEnemyTakesOneWallImpactAndExtendsProtection(GameTestHelper helper) {
        var caster = caster(helper, new Vec3(3.5, 10, 2.5));
        prepareLane(helper);
        wall(helper, 6);
        var ally = helper.spawn(EntityType.COW, new Vec3(3.5, 10, 3.2));
        ally.setNoAi(true);
        var team = helper.getLevel().getScoreboard().addPlayerTeam("aries_breaker_allies");
        team.setAllowFriendlyFire(false);
        helper.getLevel().getScoreboard().addPlayerToTeam(caster.getScoreboardName(), team);
        helper.getLevel().getScoreboard().addPlayerToTeam(ally.getScoreboardName(), team);
        var target = helper.spawnWithNoFreeWill(EntityType.COW, new Vec3(3.5, 10, 4.6));
        var maxHealth = target.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth == null) throw new IllegalStateException("Missing max health attribute on test cow");
        maxHealth.setBaseValue(40);
        target.setHealth(target.getMaxHealth());
        target.hurt(helper.getLevel().damageSources().generic(), 9);
        target.setHealth(target.getMaxHealth());
        target.setDeltaMovement(Vec3.ZERO);
        double startY = target.getY();
        var spell = SpellRegistry.ARIES_BREAKER.get();
        float damage = spell.getSpellPower(4, caster) / 100;
        spell.castSpell(helper.getLevel(), 4, caster, CastSource.SPELLBOOK, true);

        helper.runAfterDelay(8, () -> {
            helper.assertTrue(!AriesBreakerRuntime.isDashing(caster) && blockedDamage(caster),
                    "A successful hit must end the dash and leave protection");
            helper.assertTrue(ally.getHealth() == ally.getMaxHealth(), "A friendly mob must not intercept the dash");
            helper.assertTrue(target.getY() > startY + 0.5, "A direct hit must lift the target off the floor");
            helper.assertTrue(Math.abs(target.getHealth() - (target.getMaxHealth() - 3 * damage)) < 0.01,
                    "Direct and wall damage must bypass invulnerability time. Expected health " + (target.getMaxHealth() - 3 * damage)
                            + ", got " + target.getHealth() + " at " + helper.relativeVec(target.position()));
        });
        helper.runAfterDelay(17, () -> {
            helper.assertTrue(!blockedDamage(caster), "Protection must expire after a successful hit");
            helper.assertTrue(Math.abs(target.getHealth() - (target.getMaxHealth() - 3 * damage)) < 0.01,
                    "Lingering wall contact must not repeat the impact damage");
            helper.getLevel().getScoreboard().removePlayerTeam(team);
            helper.succeed();
        });
    }

    @GameTest(template = "gametest/basic_floor", timeoutTicks = 25)
    public static void wallEndsDashWithoutHittingThroughIt(GameTestHelper helper) {
        var caster = caster(helper, new Vec3(3.5, 10, 2.5));
        prepareLane(helper);
        wall(helper, 4);
        var target = helper.spawn(EntityType.COW, new Vec3(3.5, 10, 5.6));
        target.setNoAi(true);
        SpellRegistry.ARIES_BREAKER.get().castSpell(helper.getLevel(), 4, caster, CastSource.SPELLBOOK, true);
        helper.runAfterDelay(6, () -> {
            helper.assertTrue(caster.getZ() < helper.absolutePos(new BlockPos(3, 10, 4)).getZ()
                            && !AriesBreakerRuntime.isDashing(caster) && !blockedDamage(caster),
                    "A wall must stop the dash at its near side without extending protection");
            helper.assertTrue(target.getHealth() == target.getMaxHealth(),
                    "A wall must block the dash hitbox. Expected full health, got " + target.getHealth()
                            + " at " + helper.relativeVec(target.position()) + " from " + target.getLastDamageSource());
            helper.succeed();
        });
    }

    @GameTest(template = "gametest/basic_floor", timeoutTicks = 25)
    public static void clientPositionAndLateTeleportAckCannotMoveActiveDash(GameTestHelper helper) {
        var caster = caster(helper, new Vec3(3.5, 10, 2.5));
        var level = helper.getLevel();
        var start = caster.position();
        SpellRegistry.ARIES_BREAKER.get().castSpell(level, 4, caster, CastSource.SPELLBOOK, true);
        var connection = new Connection(PacketFlow.SERVERBOUND);
        var channel = new EmbeddedChannel(connection);
        var listener = new ServerGamePacketListenerImpl(level.getServer(), connection,
                caster, CommonListenerCookie.createInitial(caster.getGameProfile(), false));
        listener.teleport(start.x, start.y, start.z, 0, 0);
        helper.runAfterDelay(4, () -> {
            var before = caster.position();
            helper.assertTrue(before.z > start.z, "The dash must already have moved past the pending correction");
            listener.handleAcceptTeleportPacket(new ServerboundAcceptTeleportationPacket(1));
            helper.assertTrue(caster.position().equals(before), "A late confirmation must not restore the prior position");

            // チャンク追跡に未登録の FakePlayer でも、突進で境界を越えた後に移動パケットを処理できるようにする。
            caster.setLastSectionPos(SectionPos.of(caster));
            listener.handleMovePlayer(new ServerboundMovePlayerPacket.PosRot(before.x + 2, before.y, before.z, 75, -15, false));
            helper.assertTrue(caster.position().equals(before) && caster.getYRot() == 75 && caster.getXRot() == -15,
                    "The active dash must ignore the requested position and accept the camera rotation");
        });
        helper.runAfterDelay(12, () -> {
            channel.finishAndReleaseAll();
            helper.assertTrue(caster.position().distanceTo(start.add(0, 0, 8)) < 0.01,
                    "Changing the camera during the dash must not change its fixed path");
            helper.succeed();
        });
    }

    private static FakePlayer caster(GameTestHelper helper, Vec3 position) {
        var player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "aries_test"));
        player.setPos(helper.absoluteVec(position));
        player.setYRot(0);
        player.setXRot(-75);
        MagicData.getPlayerMagicData(player).setMana(200);
        return player;
    }

    private static boolean blockedDamage(FakePlayer player) {
        var damage = new DamageContainer(player.damageSources().generic(), 1);
        return NeoForge.EVENT_BUS.post(new LivingIncomingDamageEvent(player, damage)).isCanceled();
    }

    private static void prepareLane(GameTestHelper helper) {
        for (int z = 1; z <= 9; z++) {
            // テンプレートの境界バリアより上に、対象が自然に移動できる通路を作る。
            helper.setBlock(new BlockPos(3, 9, z), Blocks.STONE);
        }
    }

    private static void wall(GameTestHelper helper, int z) {
        helper.setBlock(new BlockPos(3, 10, z), Blocks.STONE);
        helper.setBlock(new BlockPos(3, 11, z), Blocks.STONE);
    }
}
