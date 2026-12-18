package jp.aquafactory.constellationandspells.spell.taurusshell;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import jp.aquafactory.constellationandspells.ConstellationnSpells;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public record TaurusShellState(int maximum, float remaining, long protectedUntil) {
    static final Codec<TaurusShellState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(1, Integer.MAX_VALUE).fieldOf("maximum").forGetter(TaurusShellState::maximum),
            Codec.floatRange(0, Integer.MAX_VALUE).fieldOf("remaining").forGetter(TaurusShellState::remaining),
            Codec.LONG.fieldOf("protected_until").forGetter(TaurusShellState::protectedUntil)
    ).apply(instance, TaurusShellState::new));
    private static final StreamCodec<RegistryFriendlyByteBuf, TaurusShellState> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, TaurusShellState::maximum,
            ByteBufCodecs.FLOAT, TaurusShellState::remaining,
            ByteBufCodecs.VAR_LONG, TaurusShellState::protectedUntil,
            TaurusShellState::new);

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ConstellationnSpells.MODID);
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<TaurusShellState>> TYPE =
            ATTACHMENTS.register("taurus_shell", () -> AttachmentType.builder(() -> new TaurusShellState(1, 0, 0))
                    .serialize(CODEC)
                    .sync((holder, player) -> holder == player, STREAM_CODEC)
                    .build());

    boolean protectsAt(long tick) {
        return tick < protectedUntil;
    }
}
