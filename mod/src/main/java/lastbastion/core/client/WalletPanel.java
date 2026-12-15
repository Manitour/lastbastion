package lastbastion.core.client;

import java.util.List;
import java.util.Locale;
import lastbastion.core.ClientWallet;
import lastbastion.core.Coins;
import lastbastion.core.WalletActionPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The wallet: one small coin per type with its count to the right, drawn straight on the inventory background
 * (no frame), in one row between the offhand slot and Quark's sort button. Scroll up over a coin: all coins in.
 * Scroll down: 1 out, Shift: 10.
 */
public final class WalletPanel {
    // Screen-local coordinates (the inventory image is 176 x 166). Offhand slot box x 76-93, y 61-78; Quark's sort button
    // (player inventory) x 158-167, y 71-80; main inventory from y 83. The row is centred in x 95-156 (centre 126).
    private static final int AREA_X = 95, AREA_W = 62;
    private static final int ICON_Y = 67;                 // coin: 8 x 8 (item drawn at half size), centre y 71
    private static final int ICON = 8, PAD = 2, GAP = 4;
    private static final int HIT_TOP = ICON_Y - 4, HIT_BOTTOM = ICON_Y + ICON + 4;
    private static final float ICON_SCALE = 0.5f;
    /** Count font sizes: normal first, smaller only when three coins with their counts don't fit. */
    private static final float[] TEXT_SCALES = {1f, 0.75f, 0.5f};
    private static double scrolled;

    private WalletPanel() {}

    private static int cells() {
        return Math.min(Coins.IDS.size(), 3);
    }

    /** Left edge and width of each cell (coin + count), and the count's font scale; the same for drawing and hit tests. */
    private record Layout(float scale, float[] x, float[] w, String[] text) {}

    private static Layout layout(Font font) {
        int n = cells();
        String[] text = new String[n];
        for (int i = 0; i < n; i++) text[i] = shortCount(ClientWallet.count(Coins.IDS.get(i)));
        float[] w = new float[n];
        float scale = 1f, total = 0;
        for (float s : TEXT_SCALES) {
            scale = s;
            total = GAP * (n - 1);
            for (int i = 0; i < n; i++) {
                w[i] = ICON + PAD + (font.width(text[i]) - 1) * s;   // width() counts one trailing pixel of spacing
                total += w[i];
            }
            if (total <= AREA_W) break;
        }
        float[] x = new float[n];
        float at = AREA_X + (AREA_W - total) / 2;
        for (int i = 0; i < n; i++) {
            x[i] = at;
            at += w[i] + GAP;
        }
        return new Layout(scale, x, w, text);
    }

    /** The coin under the mouse, or -1. The hit area is the coin, its count and half the gap on each side. */
    private static int hovered(InventoryScreen screen, double mouseX, double mouseY) {
        double x = mouseX - screen.getGuiLeft();
        double y = mouseY - screen.getGuiTop();
        if (y < HIT_TOP || y >= HIT_BOTTOM) return -1;
        Layout l = layout(Minecraft.getInstance().font);
        for (int i = 0; i < l.x().length; i++) {
            if (x >= l.x()[i] - GAP / 2f && x < l.x()[i] + l.w()[i] + GAP / 2f) return i;
        }
        return -1;
    }

    static void onForeground(ContainerScreenEvent.Render.Foreground event) {
        if (!(event.getContainerScreen() instanceof InventoryScreen)) return;
        GuiGraphics g = event.getGuiGraphics();
        Font font = Minecraft.getInstance().font;
        Layout l = layout(font);
        for (int i = 0; i < l.x().length; i++) {
            var item = Coins.item(Coins.IDS.get(i));
            if (item != Items.AIR) {
                g.pose().pushPose();
                g.pose().translate(l.x()[i], ICON_Y, 0);
                g.pose().scale(ICON_SCALE, ICON_SCALE, 1);
                g.renderItem(new ItemStack(item), 0, 0);
                g.pose().popPose();
            }
            // Like the "Crafting" label: dark grey, no shadow; the 7 px glyphs centred on the 8 px coin.
            g.pose().pushPose();
            g.pose().translate(l.x()[i] + ICON + PAD, ICON_Y + (ICON - 7 * l.scale()) / 2, 200);
            g.pose().scale(l.scale(), l.scale(), 1);
            g.drawString(font, l.text()[i], 0, 0, 0x404040, false);
            g.pose().popPose();
        }
    }

    /** The tooltip comes last, over everything else on the screen. */
    static void onRenderPost(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof InventoryScreen screen) || !screen.getMenu().getCarried().isEmpty()) return;
        int hover = hovered(screen, event.getMouseX(), event.getMouseY());
        if (hover < 0) return;
        String id = Coins.IDS.get(hover);
        var item = Coins.item(id);
        Component name = item == Items.AIR ? Component.literal(id) : new ItemStack(item).getHoverName();
        List<Component> lines = List.of(
                Component.translatable("lastbastion_core.wallet.count", name, String.format(Locale.ROOT, "%,d", ClientWallet.count(id))),
                Component.translatable("lastbastion_core.wallet.deposit").withStyle(ChatFormatting.GRAY),
                Component.translatable("lastbastion_core.wallet.withdraw").withStyle(ChatFormatting.GRAY));
        event.getGuiGraphics().renderComponentTooltip(Minecraft.getInstance().font, lines, event.getMouseX(), event.getMouseY());
    }

    static void onScroll(ScreenEvent.MouseScrolled.Pre event) {
        if (!(event.getScreen() instanceof InventoryScreen screen)) return;
        int hover = hovered(screen, event.getMouseX(), event.getMouseY());
        if (hover < 0) {
            scrolled = 0;
            return;
        }
        event.setCanceled(true);
        // Touchpads send small steps: one action per full notch.
        if (Math.signum(scrolled) != Math.signum(event.getScrollDeltaY())) scrolled = 0;
        scrolled += event.getScrollDeltaY();
        if (Math.abs(scrolled) < 1) return;
        boolean up = scrolled > 0;
        scrolled = 0;
        String id = Coins.IDS.get(hover);
        if (up) PacketDistributor.sendToServer(new WalletActionPayload(true, id, 0));
        else if (ClientWallet.count(id) > 0) PacketDistributor.sendToServer(new WalletActionPayload(false, id, Screen.hasShiftDown() ? 10 : 1));
    }

    /** Fits a cell of 24 px: 999, 1.2k, 12k, 999k, 1.2M ... Rounds down, so it never shows more than there is. */
    static String shortCount(int n) {
        if (n < 1000) return Integer.toString(n);
        String[] units = {"k", "M", "B"};
        double value = n;
        int unit = -1;
        while (value >= 1000 && unit < units.length - 1) {
            value /= 1000;
            unit++;
        }
        if (value < 10) return String.format(Locale.ROOT, "%.1f", Math.floor(value * 10) / 10).replace(".0", "") + units[unit];
        return (int) Math.floor(value) + units[unit];
    }
}
