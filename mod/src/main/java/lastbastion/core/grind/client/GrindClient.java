package lastbastion.core.grind.client;

import lastbastion.core.grind.GrindInit;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Grind client: the grindstone screen for {@code lastbastion_core:grindstone} and the client state reset on logout. */
public final class GrindClient {
    private GrindClient() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(GrindClient::onScreens);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> GrindClientState.clearAll());
    }

    private static void onScreens(RegisterMenuScreensEvent event) {
        event.register(GrindInit.MENU.get(), GrindScreen::new);
    }
}
