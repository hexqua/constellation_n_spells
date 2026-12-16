package jp.aquafactory.constellationandspells.gametest;

import com.mojang.authlib.GameProfile;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.capabilities.magic.SummonManager;
import io.redspace.ironsspellbooks.registries.EntityRegistry;
import jp.aquafactory.constellationandspells.ConstellationnSpells;
import jp.aquafactory.constellationandspells.registry.EffectRegistry;
import jp.aquafactory.constellationandspells.registry.SpellRegistry;
import jp.aquafactory.constellationandspells.spell.aquariuscurrent.AquariusCurrentField;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;
import java.util.stream.Stream;

@GameTestHolder(ConstellationnSpells.MODID)
@PrefixGameTestTemplate(false)
@SuppressWarnings("unused") // GameTest がアノテーションから探索する。
public final class AquariusCurrentGameTests {
    private AquariusCurrentGameTests() {}

    @GameTest(template = "gametest/basic_floor", timeoutTicks = 510)
    public static void diagonalWaterwayBlessesAlliesAcrossTerrainAndExpires(GameTestHelper helper) {
        var caster = spawn(helper, EntityType.COW, 1.5, 10, 1.5);
        caster.setYHeadRot(-45);
        caster.setXRot(-80);
        var ally = player(helper, "aquarius_ally", new Vec3(4.5, 10, 4.5));
        var scoreboard = helper.getLevel().getScoreboard();
        var team = scoreboard.addPlayerTeam("aquarius_current_test");
        team.setAllowFriendlyFire(false);
        scoreboard.addPlayerToTeam(caster.getScoreboardName(), team);
        scoreboard.addPlayerToTeam(ally.getScoreboardName(), team);

        var lowerPet = spawn(helper, EntityType.WOLF, 4.5, 8.1, 4.5);
        lowerPet.tame(ally);
        var upperSummon = spawn(helper, EntityRegistry.SUMMONED_SKELETON.get(),
                5.5, 13.9, 5.5);
        SummonManager.setOwner(upperSummon, ally);
        var diagonalMiss = spawn(helper, EntityType.WOLF, 1.5, 10, 7);
        diagonalMiss.tame(ally);
        var above = spawn(helper, EntityType.WOLF, 4.5, 14.1, 4.5);
        above.tame(ally);
        var below = spawn(helper, EntityType.WOLF, 4.5, 7, 4.5);
        below.tame(ally);
        var wild = spawn(helper, EntityType.WOLF, 4.3, 10, 5.4);
        var zombie = spawn(helper, EntityType.ZOMBIE, 5.8, 10, 5.8);
        scoreboard.addPlayerToTeam(zombie.getScoreboardName(), team);
        helper.setBlock(new BlockPos(3, 10, 3), Blocks.STONE);
        helper.setBlock(new BlockPos(3, 11, 3), Blocks.STONE);

        var field = cast(helper, caster, 4);
        helper.assertTrue(field.position().distanceTo(helper.absoluteVec(
                new Vec3(1.5 + Math.sqrt(0.5), 10, 1.5 + Math.sqrt(0.5)))) < 0.001,
                "The field must begin one horizontal block from the caster's feet regardless of pitch or floor");
        caster.setPos(helper.absoluteVec(new Vec3(2, 10, 3.6)));
        double speed = ally.getAttributeValue(Attributes.MOVEMENT_SPEED);
        double stepHeight = ally.getAttributeValue(Attributes.STEP_HEIGHT);

        helper.runAfterDelay(19, () -> helper.assertTrue(!blessed(ally), "The deployment must not grant any blessing"));
        helper.runAfterDelay(22, () -> {
            helper.assertTrue(Stream.of(caster, ally, lowerPet, upperSummon).allMatch(AquariusCurrentGameTests::blessed),
                    "The caster, teammate, pet and summon must be blessed across walls and heights");
            helper.assertTrue(Stream.of(diagonalMiss, above, below, wild, zombie).noneMatch(AquariusCurrentGameTests::blessed),
                    "Entities outside the rotated bounds, wild animals and even teamed hostile mobs must remain unblessed");
            assertAttributes(helper, ally, speed * 2, stepHeight + 1.5);
        });
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(blessed(ally), "The blessing must still be refreshed after its original duration");
            team.setAllowFriendlyFire(true);
        });
        helper.runAfterDelay(170, () -> {
            helper.assertTrue(!blessed(ally), "Enabling friendly fire must stop refreshing the teammate");
            helper.assertTrue(!blessed(lowerPet) && !blessed(upperSummon),
                    "Enabling friendly fire must stop refreshing the teammate's companions");
            helper.assertTrue(blessed(caster), "Changing friendly fire must not affect the caster's own blessing");
            assertAttributes(helper, ally, speed, stepHeight);
            team.setAllowFriendlyFire(false);
        });
        helper.runAfterDelay(182, () -> {
            assertAttributes(helper, ally, speed * 2, stepHeight + 1.5);
            ally.setPos(helper.absoluteVec(new Vec3(0.5, 10, 0.5)));
        });
        helper.runAfterDelay(250, () -> {
            helper.assertTrue(!field.isRemoved() && !blessed(ally), "Leaving the waterway must stop refreshing the blessing");
            assertAttributes(helper, ally, speed, stepHeight);
            ally.setPos(helper.absoluteVec(new Vec3(4.5, 10, 4.5)));
        });
        helper.runAfterDelay(399, () -> helper.assertTrue(!field.isRemoved() && blessed(ally),
                "The field must maintain the blessing until the end of its lifetime"));
        helper.runAfterDelay(402, () -> helper.assertTrue(field.isRemoved() && blessed(ally),
                "Field expiry must stop pulses and leave the last blessing to expire naturally"));
        helper.runAfterDelay(462, () -> {
            try {
                helper.assertTrue(!blessed(ally), "The blessing must expire after the field has gone");
                assertAttributes(helper, ally, speed, stepHeight);
            } finally {
                SummonManager.removeSummon(upperSummon);
                scoreboard.removePlayerTeam(team);
                ally.discard();
            }
            helper.succeed();
        });
    }

    @GameTest(template = "gametest/basic_floor", timeoutTicks = 160)
    public static void strongerBlessingWinsAndWeakerWaterwayRestoresItAfterExpiry(GameTestHelper helper) {
        var caster = player(helper, "aquarius_caster", new Vec3(2.5, 10, 1.5));
        var pet = spawn(helper, EntityType.WOLF, 2.5, 10, 4.5);
        pet.setTame(true, true);
        pet.setOwnerUUID(caster.getUUID());
        double speed = pet.getAttributeValue(Attributes.MOVEMENT_SPEED);
        double stepHeight = pet.getAttributeValue(Attributes.STEP_HEIGHT);

        var weakField = cast(helper, caster, 1);
        helper.runAfterDelay(22, () -> {
            assertAttributes(helper, pet, speed * 1.4, stepHeight + 1.5);
            var strongField = cast(helper, caster, 4);
            helper.runAfterDelay(22, () -> {
                assertAttributes(helper, pet, speed * 2, stepHeight + 1.5);
                strongField.discard();
            });
        });
        helper.runAfterDelay(110, () -> {
            assertAttributes(helper, pet, speed * 1.4, stepHeight + 1.5);
            caster.discard();
        });
        helper.runAfterDelay(112, () -> {
            helper.assertTrue(weakField.isRemoved(), "Removing the caster must remove their active field");
            helper.succeed();
        });
    }

    private static AquariusCurrentField cast(GameTestHelper helper, LivingEntity caster, int spellLevel) {
        var level = helper.getLevel();
        var nearby = new AABB(caster.blockPosition()).inflate(3);
        var existing = level.getEntitiesOfClass(AquariusCurrentField.class, nearby);
        var source = caster instanceof FakePlayer ? CastSource.SPELLBOOK : CastSource.MOB;
        SpellRegistry.AQUARIUS_CURRENT.get().onCast(level, spellLevel, caster, source, MagicData.getPlayerMagicData(caster));
        return level.getEntitiesOfClass(AquariusCurrentField.class, nearby, field -> !existing.contains(field)).getFirst();
    }

    private static <T extends Mob> T spawn(GameTestHelper helper, EntityType<T> type, double x, double y, double z) {
        var position = new Vec3(x, y, z);
        var mob = helper.spawn(type, BlockPos.containing(position));
        mob.setNoAi(true);
        mob.setNoGravity(true);
        mob.setInvulnerable(true);
        mob.setPos(helper.absoluteVec(position));
        return mob;
    }

    private static boolean blessed(LivingEntity entity) {
        return entity.hasEffect(EffectRegistry.AQUARIUS_BLESSING);
    }

    private static FakePlayer player(GameTestHelper helper, String name, Vec3 position) {
        var level = helper.getLevel();
        var player = new TickingTestPlayer(level, new GameProfile(UUID.randomUUID(), name));
        player.setPos(helper.absoluteVec(position));
        player.setYHeadRot(0);
        player.setNoGravity(true);
        level.addNewPlayer(player);
        return player;
    }

    // 模擬ログインに依存せず、効果と属性を実際のプレイヤーの tick で更新する。
    private static final class TickingTestPlayer extends FakePlayer {
        private TickingTestPlayer(ServerLevel level, GameProfile profile) {
            super(level, profile);
        }

        @Override
        public void tick() {
            doTick();
        }
    }

    private static void assertAttributes(GameTestHelper helper, LivingEntity target, double speed, double stepHeight) {
        double actualSpeed = target.getAttributeValue(Attributes.MOVEMENT_SPEED);
        double actualStepHeight = target.getAttributeValue(Attributes.STEP_HEIGHT);
        helper.assertTrue(Math.abs(actualSpeed - speed) < 0.001,
                "Expected movement speed " + speed + " but was " + actualSpeed);
        helper.assertTrue(Math.abs(actualStepHeight - stepHeight) < 0.001,
                "Expected step height " + stepHeight + " but was " + actualStepHeight);
    }
}
