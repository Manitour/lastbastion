package lastbastion.core.gear;

import io.netty.buffer.ByteBuf;
import lastbastion.core.LastBastionCore;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server to client: the forging data (tooltips and stats need it; odds are never computed on the client). */
public record GearDataSyncPayload(GearData data) implements CustomPacketPayload {
    public static final Type<GearDataSyncPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(LastBastionCore.MODID, "gear_data"));
    public static final StreamCodec<ByteBuf, GearDataSyncPayload> STREAM_CODEC = ByteBufCodecs.fromCodec(GearData.CODEC)
            .map(GearDataSyncPayload::new, GearDataSyncPayload::data);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
