package jp.aquafactory.constellationandspells.spell.ariesbreaker;

import jp.aquafactory.constellationandspells.ConstellationnSpells;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

public record AriesBreakerMotionPayload(Vec3 direction) implements CustomPacketPayload {
    public static final Type<AriesBreakerMotionPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(ConstellationnSpells.MODID, "aries_breaker_motion"));
    private static final StreamCodec<FriendlyByteBuf, AriesBreakerMotionPayload> CODEC = StreamCodec.of(
            (buffer, payload) -> buffer.writeVec3(payload.direction), buffer -> new AriesBreakerMotionPayload(buffer.readVec3()));
    private static Consumer<AriesBreakerMotionPayload> clientHandler = ignored -> {};

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC, (payload, context) -> clientHandler.accept(payload));
    }

    public static void setClientHandler(Consumer<AriesBreakerMotionPayload> handler) {
        clientHandler = handler;
    }

    @Override
    public @NotNull Type<AriesBreakerMotionPayload> type() {
        return TYPE;
    }
}
