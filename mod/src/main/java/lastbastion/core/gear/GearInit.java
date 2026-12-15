package lastbastion.core.gear;

import lastbastion.core.LastBastionCore;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Gear package: the weapon component, balancing data and its sync, +N stats, /lbgear. */
public final class GearInit {
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, LastBastionCore.MODID);

    /** {@code lastbastion_core:weapon}: never rename. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<WeaponData>> WEAPON = COMPONENTS.registerComponentType("weapon",
            b -> b.persistent(WeaponData.CODEC).networkSynchronized(WeaponData.STREAM_CODEC));

    private GearInit() {}

    public static void register(IEventBus modBus) {
        COMPONENTS.register(modBus);
        modBus.addListener(GearInit::registerPayloads);
        NeoForge.EVENT_BUS.addListener((AddReloadListenerEvent e) -> e.addListener(new GearReload()));
        NeoForge.EVENT_BUS.addListener(GearInit::onSync);
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> GearCommands.register(e.getDispatcher()));
        NeoForge.EVENT_BUS.addListener(GearAttributes::onModifiers);
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(GearDataSyncPayload.TYPE, GearDataSyncPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> GearApi.setData(payload.data())));
    }

    private static void onSync(OnDatapackSyncEvent event) {
        GearDataSyncPayload payload = new GearDataSyncPayload(GearApi.data());
        event.getRelevantPlayers().forEach(p -> PacketDistributor.sendToPlayer(p, payload));
    }
}
