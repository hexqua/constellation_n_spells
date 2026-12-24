package jp.aquafactory.constellationandspells.spell.cancerpincer;

import jp.aquafactory.constellationandspells.ConstellationnSpells;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;

public record CancerPincerMotionPayload(Action action) implements CustomPacketPayload {
    public enum Action { START, RESTORE, END }

    private static final Type<CancerPincerMotionPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(ConstellationnSpells.MODID, "cancer_pincer_motion"));
    private static final StreamCodec<FriendlyByteBuf, CancerPincerMotionPayload> CODEC = StreamCodec.of(
            (buffer, payload) -> buffer.writeEnum(payload.action),
            buffer -> new CancerPincerMotionPayload(buffer.readEnum(Action.class)));
    private static Consumer<Action> clientHandler = ignored -> {};

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC, (payload, context) -> clientHandler.accept(payload.action));
    }

    public static void setClientHandler(Consumer<Action> handler) {
        clientHandler = handler;
    }

    @Override
    public @NotNull Type<CancerPincerMotionPayload> type() {
        return TYPE;
    }
}
