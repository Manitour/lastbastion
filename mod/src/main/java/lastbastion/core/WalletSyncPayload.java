package lastbastion.core;

import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server to client: the whole wallet of the receiving player. */
public record WalletSyncPayload(Map<String, Integer> coins) implements CustomPacketPayload {
    public static final Type<WalletSyncPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(LastBastionCore.MODID, "wallet_sync"));
    public static final StreamCodec<ByteBuf, WalletSyncPayload> STREAM_CODEC = ByteBufCodecs
            .<ByteBuf, String, Integer, Map<String, Integer>>map(HashMap::new, ByteBufCodecs.stringUtf8(256), ByteBufCodecs.VAR_INT, 64)
            .map(WalletSyncPayload::new, WalletSyncPayload::coins);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
