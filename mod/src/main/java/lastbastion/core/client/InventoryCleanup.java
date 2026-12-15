package lastbastion.core.client;

import com.mojang.logging.LogUtils;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.RecipeBookType;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.slf4j.Logger;

/**
 * Survival inventory without the recipe book (button and book) and without the ManasCore tab bar
 * (grass block tab, "Page 1 of 1", comes with Tensura). The progression map button is off in the
 * ProgressiveStages config (client.show_inventory_button).
 */
public final class InventoryCleanup {
    private static final Logger LOG = LogUtils.getLogger();
    private static final String MANAS_TABS = "io.github.manasmods.manascore.inventory.client.widget.InventoryTabSwitcherWidget";
    private static boolean warned;

    private InventoryCleanup() {}

    /** The book must be shut before the screen lays itself out, or the inventory sits off-centre with no button to close it. */
    static void onInitPre(ScreenEvent.Init.Pre event) {
        if (!(event.getScreen() instanceof InventoryScreen)) return;
        var player = Minecraft.getInstance().player;
        if (player != null) player.getRecipeBook().setOpen(RecipeBookType.CRAFTING, false);
    }

    static void onInitPost(ScreenEvent.Init.Post event) {
        List<GuiEventListener> remove = new java.util.ArrayList<>();
        for (GuiEventListener listener : event.getListenersList()) {
            if (listener.getClass().getName().equals(MANAS_TABS)) {
                clearTabs(listener);
                remove.add(listener);
            }
        }
        if (event.getScreen() instanceof InventoryScreen screen) {
            int x = screen.getGuiLeft() + 104;
            int y = screen.height / 2 - 22;
            for (GuiEventListener listener : event.getListenersList()) {
                if (listener instanceof ImageButton button && button.getX() == x && button.getY() == y) remove.add(listener);
            }
        }
        remove.forEach(event::removeListener);
    }

    /** The screen mixin of ManasCore still draws the tab backgrounds from the removed widget: empty its tab list. */
    private static void clearTabs(Object widget) {
        try {
            Field field = widget.getClass().getDeclaredField("tabs");
            field.setAccessible(true);
            if (field.get(widget) instanceof Map<?, ?> tabs) tabs.clear();
        } catch (ReflectiveOperationException | RuntimeException e) {
            if (!warned) LOG.warn("Last Bastion Core: could not empty the ManasCore tab bar", e);
            warned = true;
        }
    }
}
