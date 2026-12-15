package lastbastion.core;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** The Last Bastion pack mod. S11c: the coin wallet (server half here, screen half in client/). */
@Mod(LastBastionCore.MODID)
public class LastBastionCore {
    public static final String MODID = "lastbastion_core";

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, MODID);

    /** Saved with the player, kept on death; a dimension change keeps the same player object. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Wallet>> WALLET = ATTACHMENTS.register("wallet",
            () -> AttachmentType.builder(() -> Wallet.EMPTY).serialize(Wallet.CODEC).copyOnDeath().build());

    public LastBastionCore(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        modBus.addListener(LastBastionCore::registerPayloads);
        NeoForge.EVENT_BUS.register(WalletServer.class);
        lastbastion.core.gear.GearInit.register(modBus);
        lastbastion.core.grind.GrindInit.register(modBus);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(WalletActionPayload.TYPE, WalletActionPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof net.minecraft.server.level.ServerPlayer player) WalletServer.handle(player, payload);
                }));
        registrar.playToClient(WalletSyncPayload.TYPE, WalletSyncPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ClientWallet.set(payload.coins())));
    }
}
