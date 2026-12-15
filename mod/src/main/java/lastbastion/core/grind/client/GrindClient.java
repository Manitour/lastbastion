package lastbastion.core.grind.client;

import com.mojang.logging.LogUtils;
import java.util.Map;
import lastbastion.core.LastBastionCore;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

/**
 * Grind client: the grindstone screen. The menu type is looked up in the registry (id {@code lastbastion_core:grindstone},
 * else the first {@code lastbastion_core} menu with "grind" in its path), so this package does not depend on the server classes.
 */
public final class GrindClient {
    private static final Logger LOGGER = LogUtils.getLogger();

    private GrindClient() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(GrindClient::onScreens);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> GrindClientState.clearAll());
    }

    private static void onScreens(RegisterMenuScreensEvent event) {
        MenuType<?> type = BuiltInRegistries.MENU.get(ResourceLocation.fromNamespaceAndPath(LastBastionCore.MODID, "grindstone"));
        if (type == null) {
            for (Map.Entry<net.minecraft.resources.ResourceKey<MenuType<?>>, MenuType<?>> e : BuiltInRegistries.MENU.entrySet()) {
                ResourceLocation id = e.getKey().location();
                if (id.getNamespace().equals(LastBastionCore.MODID) && id.getPath().contains("grind")) {
                    type = e.getValue();
                    break;
                }
            }
        }
        if (type == null) {
            LOGGER.warn("[lastbastion_core] no grindstone menu registered: grind screen not wired");
            return;
        }
        register(event, type);
    }

    @SuppressWarnings("unchecked")
    private static void register(RegisterMenuScreensEvent event, MenuType<?> type) {
        event.register((MenuType<AbstractContainerMenu>) type, GrindScreen::new);
    }
}
