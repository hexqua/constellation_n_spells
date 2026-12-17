package jp.aquafactory.constellationandspells.spell.ariesbreaker;

import jp.aquafactory.constellationandspells.ConstellationnSpells;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.jetbrains.annotations.NotNull;

public record AriesBreakerInputPayload(float forward, float strafe) implements CustomPacketPayload {
    public static final Type<AriesBreakerInputPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(ConstellationnSpells.MODID, "aries_breaker_input"));
    private static final StreamCodec<FriendlyByteBuf, AriesBreakerInputPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, AriesBreakerInputPayload::forward,
            ByteBufCodecs.FLOAT, AriesBreakerInputPayload::strafe,
            AriesBreakerInputPayload::new);

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, (payload, context) -> {
            if (context.player() instanceof ServerPlayer player) AriesBreakerRuntime.updateInput(player, payload);
        });
    }

    @Override
    public @NotNull Type<AriesBreakerInputPayload> type() {
        return TYPE;
    }
}
