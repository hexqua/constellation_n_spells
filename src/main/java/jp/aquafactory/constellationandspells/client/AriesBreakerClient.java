package jp.aquafactory.constellationandspells.client;

import jp.aquafactory.constellationandspells.ConstellationnSpells;
import jp.aquafactory.constellationandspells.spell.ariesbreaker.AriesBreakerInputPayload;
import jp.aquafactory.constellationandspells.spell.ariesbreaker.AriesBreakerMotionPayload;
import jp.aquafactory.constellationandspells.spell.ariesbreaker.AriesBreakerMovement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = ConstellationnSpells.MODID, value = Dist.CLIENT)
public final class AriesBreakerClient {
    private static final int INPUT_REFRESH_TICKS = 5;
    private static LocalPlayer owner;
    private static AriesBreakerInputPayload lastInput;
    private static int lastSent;
    private static Vec3 direction = Vec3.ZERO;
    private static int remaining;

    private AriesBreakerClient() {}

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> AriesBreakerMotionPayload.setClientHandler(AriesBreakerClient::receive));
    }

    private static void receive(AriesBreakerMotionPayload payload) {
        var player = Minecraft.getInstance().player;
        if (player == null || !player.isAlive()) return;
        bind(player);
        direction = payload.direction();
        remaining = direction.equals(Vec3.ZERO) ? 0 : AriesBreakerMovement.DURATION;
        player.setDeltaMovement(Vec3.ZERO);
    }

    public static void sendInput(LocalPlayer player, boolean beforeCast) {
        bind(player);
        float forward = player.input.forwardImpulse;
        float strafe = player.input.leftImpulse;
        if (beforeCast && player.input.getClass() == KeyboardInput.class) {
            // 詠唱キーの送信は入力 tick より先に走れるため、直前の方向にはキーの現在値を使う。
            var options = Minecraft.getInstance().options;
            forward = axis(options.keyUp.isDown(), options.keyDown.isDown());
            strafe = axis(options.keyLeft.isDown(), options.keyRight.isDown());
        }
        var input = new AriesBreakerInputPayload(forward, strafe);
        if (beforeCast || !input.equals(lastInput) || player.tickCount - lastSent >= INPUT_REFRESH_TICKS) {
            PacketDistributor.sendToServer(input);
            lastInput = input;
            lastSent = player.tickCount;
        }
    }

    private static int axis(boolean positive, boolean negative) {
        return (positive ? 1 : 0) - (negative ? 1 : 0);
    }

    public static boolean travel(Player player) {
        if (player != owner || player != Minecraft.getInstance().player || direction.equals(Vec3.ZERO)) return false;
        if (remaining > 0) {
            var requested = direction.scale(AriesBreakerMovement.STEP);
            var allowed = AriesBreakerMovement.clip(player, requested);
            AriesBreakerMovement.move(player, allowed);
            if (allowed.distanceToSqr(requested) > 1e-10) remaining = 0;
            else remaining--;
        } else {
            AriesBreakerMovement.move(player, Vec3.ZERO);
        }
        return true;
    }

    private static void bind(LocalPlayer player) {
        if (owner == player) return;
        owner = player;
        lastInput = null;
        direction = Vec3.ZERO;
        remaining = 0;
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var client = Minecraft.getInstance();
        if (client.player == null || !client.player.isAlive()) bind(null);
        else if (!client.isPaused()) sendInput(client.player, false);
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        bind(null);
    }
}
