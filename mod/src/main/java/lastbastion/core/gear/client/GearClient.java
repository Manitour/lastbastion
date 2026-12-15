package lastbastion.core.gear.client;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;

/** Gear client: weapon tooltip. */
public final class GearClient {
    private GearClient() {}

    public static void register(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener(GearTooltip::onTooltip);
    }
}
