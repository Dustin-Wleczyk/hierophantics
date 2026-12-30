package robotgiggle.hierophantics;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public record HallucinationPacket(int minds, double boost) implements CustomPacketPayload {
    public static final Type<HallucinationPacket> TYPE = new Type<>(Identifier.parse("hierophantics:hallucination"));
    public static final StreamCodec<RegistryFriendlyByteBuf, HallucinationPacket> CODEC =
        StreamCodec.composite(ByteBufCodecs.VAR_INT, HallucinationPacket::minds,
            ByteBufCodecs.DOUBLE, HallucinationPacket::boost, HallucinationPacket::new);

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToClient(TYPE, CODEC);
    }

    public static void send(ServerPlayer player, int minds, double boost) {
        if (player.connection != null && player.connection.hasChannel(TYPE)) {
            PacketDistributor.sendToPlayer(player, new HallucinationPacket(minds, boost));
        }
    }

    @Override public Type<HallucinationPacket> type() { return TYPE; }
}
