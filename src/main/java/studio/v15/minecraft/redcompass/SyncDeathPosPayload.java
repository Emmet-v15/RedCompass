package studio.v15.minecraft.redcompass;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.GlobalPos;


public record SyncDeathPosPayload(GlobalPos deathPos) implements CustomPayload {

    public static final Identifier ID = Identifier.of("redcompass", "sync_death_pos");
    public static final Id<SyncDeathPosPayload> PAYLOAD_ID = new Id<>(ID);

    public static final PacketCodec<ByteBuf, SyncDeathPosPayload> CODEC =
            GlobalPos.PACKET_CODEC.xmap(
                    SyncDeathPosPayload::new,
                    SyncDeathPosPayload::deathPos
            );

    @Override
    public Id<? extends CustomPayload> getId() {
        return PAYLOAD_ID;
    }
}
