package lastbastion.core.client;

import lastbastion.core.ClientWallet;
import lastbastion.core.LastBastionCore;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Client half: the wallet panel in the survival inventory and the cleaned-up inventory screen. */
@Mod(value = LastBastionCore.MODID, dist = Dist.CLIENT)
public class LastBastionCoreClient {
    public LastBastionCoreClient() {
        NeoForge.EVENT_BUS.addListener(InventoryCleanup::onInitPre);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, InventoryCleanup::onInitPost);
        NeoForge.EVENT_BUS.addListener(WalletPanel::onForeground);
        NeoForge.EVENT_BUS.addListener(WalletPanel::onRenderPost);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, WalletPanel::onScroll);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> ClientWallet.clear());
    }
}
