package lastbastion.core;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client to server: deposit (all coins of all types) or withdraw (amount of one type). The server checks everything. */
public record WalletActionPayload(boolean deposit, String coin, int amount) implements CustomPacketPayload {
    public static final Type<WalletActionPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(LastBastionCore.MODID, "wallet_action"));
    public static final StreamCodec<ByteBuf, WalletActionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, WalletActionPayload::deposit,
            ByteBufCodecs.stringUtf8(256), WalletActionPayload::coin,
            ByteBufCodecs.VAR_INT, WalletActionPayload::amount,
            WalletActionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
