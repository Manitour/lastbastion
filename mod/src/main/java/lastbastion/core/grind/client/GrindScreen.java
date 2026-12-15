package lastbastion.core.grind.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import lastbastion.core.LastBastionCore;
import lastbastion.core.gear.GearApi;
import lastbastion.core.gear.GearData;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

/**
 * The Bastion Grindstone screen (slices/FORGE-grind.md). Left: the menu's slots (slot 0 weapon, slot 1 rune, player inventory),
 * placed where the menu puts them. Right: the odds card with the Grind button. During a try an overlay covers the whole
 * screen: first the timing needle (labelled zones poor | good | PERFECT | good | poor, a "ready..." pause, then the needle
 * bounces left-right until SPACE or a click), then the result with shake, sparks, popped gems, remnant and the
 * double-or-nothing offer. All odds come from the server; the client only adds the timing bonus for the explanation.
 */
public class GrindScreen extends AbstractContainerScreen<AbstractContainerMenu> implements GrindClientState.Listener {
    private static final String K = "gui." + LastBastionCore.MODID + ".grind.";
    private static final int LEFT_W = 176, CARD_W = 184;
    private static final int C_UP = 0x3CC85A, C_SAME = 0x8A8A96, C_DOWN = 0xE08A2A, C_BREAK = 0xE04040, C_RUNE = 0x5AC8F0,
            C_GOLD = 0xFFD24A, C_TEXT = 0xE6E6EE, C_DIM = 0x9A9AAA, C_NOTHING = 0xB070E0;
    private static final int WAIT_MS = 3000;

    private enum Mode { ODDS, WAIT_SPIN, SPIN, RESULT }

    /** Odds of the running try, permille; for a double "same" is 0 and the rest is "nothing". */
    private record Base(int success, int same, int down, int brk, boolean dbl) {}

    private Mode mode = Mode.ODDS;
    private GrindClientState.Odds odds;
    private Component error;
    private long waitAt;

    private GrindClientState.Spin spin;
    private long spinAt, strikeAt;
    private long strikeMs = -1;
    private int localTier = -1;
    private boolean timedOut;
    private Base base;
    private int tryTarget;
    private ItemStack tryWeapon = ItemStack.EMPTY;

    private GrindClientState.Result result;
    private GrindClientState.Result offer;
    private long resultAt;
    private boolean offerClosed;

    private final GrindFx fx = new GrindFx();
    private Button grindBtn, doubleBtn, walkBtn, continueBtn;
    private int invTop = 84;
    private boolean swallowRelease;
    private final List<Hover> hovers = new ArrayList<>();
    private static final ItemStack GHOST_WEAPON = new ItemStack(Items.IRON_SWORD);
    private final ItemStack ghostRune = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(LastBastionCore.MODID, "protection_rune")));

    private record Hover(int x, int y, ItemStack stack) {}

    public GrindScreen(AbstractContainerMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
    }

    // ---------------------------------------------------------------- setup

    @Override
    protected void init() {
        int maxY = 0;
        invTop = Integer.MAX_VALUE;
        for (Slot s : menu.slots) {
            maxY = Math.max(maxY, s.y);
            if (s.container instanceof Inventory) invTop = Math.min(invTop, s.y);
        }
        if (invTop == Integer.MAX_VALUE) invTop = 84;
        imageWidth = LEFT_W + CARD_W;
        imageHeight = Math.max(166, maxY + 16 + 8);
        inventoryLabelY = invTop - 11;
        super.init();

        int cardX = leftPos + LEFT_W, cardBottom = topPos + imageHeight - 4;
        grindBtn = addRenderableWidget(Button.builder(tr("button.grind"), b -> pressGrind())
                .bounds(cardX + 4, cardBottom - 26, CARD_W - 14, 20).build());
        int ox = leftPos + 4, ow = imageWidth - 8, by = topPos + imageHeight - 4 - 26;
        // drawn by the overlay, so only added as input widgets
        doubleBtn = addWidget(Button.builder(tr("button.double"), b -> pressDouble(true)).bounds(ox + 12, by, 150, 20).build());
        walkBtn = addWidget(Button.builder(tr("button.walk"), b -> pressDouble(false)).bounds(ox + ow - 12 - 150, by, 150, 20).build());
        continueBtn = addWidget(Button.builder(tr("button.continue"), b -> setMode(Mode.ODDS))
                .bounds(leftPos + imageWidth / 2 - 60, by, 120, 20).build());

        GrindClientState.listen(this);
        if (odds == null) odds = GrindClientState.lastOdds();
        updateWidgets();
    }

    @Override
    public void removed() {
        GrindClientState.clear(this);
        super.removed();
    }

    private void setMode(Mode m) {
        mode = m;
        if (m == Mode.WAIT_SPIN) waitAt = now();
        setFocused(null);
        updateWidgets();
    }

    private boolean offerLive() {
        return mode == Mode.RESULT && result != null && result.doubleOffer() && !offerClosed;
    }

    private void updateWidgets() {
        if (grindBtn == null) return;
        boolean card = mode == Mode.ODDS || mode == Mode.WAIT_SPIN;
        grindBtn.visible = card;
        grindBtn.active = mode == Mode.ODDS && odds != null && odds.target() > 0 && odds.blockReason() == 0;
        doubleBtn.visible = walkBtn.visible = offerLive();
        continueBtn.visible = mode == Mode.RESULT && !offerLive();
    }

    // ---------------------------------------------------------------- server messages

    @Override
    public void onOdds(GrindClientState.Odds o) {
        odds = o;
        if (mode == Mode.WAIT_SPIN && o.blockReason() != 0) setMode(Mode.ODDS);
        updateWidgets();
    }

    @Override
    public void onSpin(GrindClientState.Spin s) {
        spin = s;
        spinAt = now();
        strikeMs = -1;
        localTier = -1;
        timedOut = false;
        error = null;
        if (s.isDouble() && offer != null) {
            base = new Base(offer.dblSuccess(), 0, 0, offer.dblBreak(), true);
            tryTarget = offer.level() + 1;
        } else if (odds != null) {
            base = new Base(odds.success(), odds.same(), odds.down(), odds.brk(), false);
            tryTarget = odds.target();
        } else {
            base = null;
            tryTarget = 0;
        }
        tryWeapon = menu.slots.isEmpty() ? ItemStack.EMPTY : menu.slots.get(0).getItem().copy();
        offerClosed = false;
        setMode(Mode.SPIN);
    }

    @Override
    public void onResult(GrindClientState.Result r) {
        result = r;
        resultAt = now();
        offerClosed = false;
        if (r.doubleOffer()) offer = r;
        if (tryWeapon.isEmpty() && !menu.slots.isEmpty()) tryWeapon = menu.slots.get(0).getItem().copy();
        setMode(Mode.RESULT);
        float cx = leftPos + 4 + 12 + 16, cy = topPos + 4 + 10 + 16;
        switch (r.outcome()) {
            case 0 -> {
                fx.burst(cx, cy, 44, 170, 0xFFD24A, 0xFFF4B0, 0xFFFFFF, 0x7CFF8A);
                fx.flash(C_GOLD, 260);
                fx.shake(1.5f, 140);
            }
            case 1 -> {
                fx.burst(cx, cy, 12, 60, 0xAAAAAA, 0x777777);
                fx.shake(2, 220);
            }
            case 2 -> {
                fx.burst(cx, cy, 22, 110, 0xE08A2A, 0xFFB050, 0x888888);
                fx.flash(C_DOWN, 220);
                fx.shake(4, 380);
            }
            case 3 -> {
                fx.burst(cx, cy, 32, 140, 0x5AC8F0, 0xB0F0FF, 0xFFFFFF);
                fx.flash(C_RUNE, 280);
                fx.shake(4, 380);
            }
            case 4 -> {
                fx.burst(cx, cy, 70, 230, 0xE04040, 0xFF8A3A, 0xFFE0A0, 0x8A8A8A);
                fx.flash(C_BREAK, 380);
                fx.shake(7, 600);
                fx.gems(cx, cy, r.gemsOut(), 0x55FFEE);
                fx.gems(cx, cy, r.gemsLost(), 0x4A4A55);
            }
            default -> {
                fx.burst(cx, cy, 22, 110, C_NOTHING, 0x888888);
                fx.shake(4, 380);
            }
        }
    }

    // ---------------------------------------------------------------- actions

    private void pressGrind() {
        if (mode != Mode.ODDS) return;
        if (!GrindClientNet.start()) {
            error = tr("error.net");
            return;
        }
        error = null;
        setMode(Mode.WAIT_SPIN);
    }

    private void pressDouble(boolean accept) {
        if (!offerLive()) return;
        offerClosed = true;
        GrindClientNet.dbl(accept);
        setMode(accept ? Mode.WAIT_SPIN : Mode.ODDS);
    }

    private void strike() {
        if (mode != Mode.SPIN || strikeMs >= 0 || timedOut) return;
        long el = needleMs();
        if (el < 0) return;                       // still "ready..."
        strikeMs = el;
        strikeAt = now();
        localTier = tierAt(posAt(el));
        GrindClientNet.strike((int) Math.min(Integer.MAX_VALUE, el));
        float[] n = needleXY();
        switch (localTier) {
            case 2 -> fx.burst(n[0], n[1], 18, 120, 0x7CFF8A, 0xFFFFFF, C_GOLD);
            case 1 -> fx.burst(n[0], n[1], 10, 90, 0xE8C040, 0xFFFFFF);
            default -> fx.burst(n[0], n[1], 5, 50, 0x999999);
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (mode == Mode.ODDS) return super.keyPressed(keyCode, scanCode, modifiers);
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || minecraft.options.keyInventory.matches(keyCode, scanCode)) {
            onClose();                             // the server rolls anyway
            return true;
        }
        if (mode == Mode.SPIN && keyCode == GLFW.GLFW_KEY_SPACE) strike();
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (mode == Mode.ODDS) return super.mouseClicked(mouseX, mouseY, button);
        swallowRelease = true;
        if (mode == Mode.SPIN) {
            if (button == 0) strike();
        } else if (mode == Mode.RESULT && button == 0) {
            for (Button b : List.of(doubleBtn, walkBtn, continueBtn)) {
                if (b.visible && b.mouseClicked(mouseX, mouseY, button)) break;
            }
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (swallowRelease || mode != Mode.ODDS) {
            swallowRelease = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        return mode != Mode.ODDS || super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    // ---------------------------------------------------------------- render

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        tickTimers();
        fx.update();
        float[] off = fx.shake();
        hovers.clear();
        g.pose().pushPose();
        g.pose().translate(off[0], off[1], 0);
        super.render(g, mouseX, mouseY, partialTick);
        if (mode == Mode.ODDS || mode == Mode.WAIT_SPIN) {
            renderTooltip(g, mouseX, mouseY);
        } else {
            g.pose().pushPose();
            g.pose().translate(0, 0, 400);
            if (mode == Mode.SPIN) renderSpin(g);
            else renderResult(g, mouseX, mouseY, partialTick);
            fx.render(g, leftPos + 4, topPos + 4, leftPos + imageWidth - 4, topPos + imageHeight - 4);
            g.pose().popPose();
        }
        for (Hover h : hovers) {
            if (mouseX >= h.x() && mouseX < h.x() + 16 && mouseY >= h.y() && mouseY < h.y() + 16) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 400);
                g.renderTooltip(font, h.stack(), mouseX, mouseY);
                g.pose().popPose();
                break;
            }
        }
        g.pose().popPose();
    }

    private void tickTimers() {
        long t = now();
        if (mode == Mode.WAIT_SPIN && t - waitAt > WAIT_MS) {
            error = tr("error.no_answer");
            setMode(Mode.ODDS);
        }
        if (mode == Mode.SPIN && strikeMs < 0 && !timedOut && needleMs() > spin.timeoutMs()) timedOut = true;
        if (offerLive() && t - resultAt > offerMs()) {
            offerClosed = true;
            updateWidgets();
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        panel(g, leftPos, topPos, imageWidth, imageHeight);
        for (Slot s : menu.slots) slotFrame(g, leftPos + s.x, topPos + s.y);
        ghost(g, 0, GHOST_WEAPON);
        ghost(g, 1, ghostRune);
        if (mode == Mode.ODDS || mode == Mode.WAIT_SPIN) renderCard(g);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        super.renderLabels(g, mouseX, mouseY);
        slotLabel(g, 0, tr("weapon"));
        slotLabel(g, 1, tr("rune"));
    }

    /** Faint item in an empty machine slot so the player sees what goes where. */
    private void ghost(GuiGraphics g, int index, ItemStack icon) {
        if (menu.slots.size() <= index || icon.isEmpty()) return;
        Slot s = menu.slots.get(index);
        if (s.container instanceof Inventory || s.hasItem()) return;
        int x = leftPos + s.x, y = topPos + s.y;
        g.renderFakeItem(icon, x, y);
        g.pose().pushPose();
        g.pose().translate(0, 0, 250);
        g.fill(x, y, x + 16, y + 16, 0xB08B8B8B);
        g.pose().popPose();
    }

    private void slotLabel(GuiGraphics g, int index, Component label) {
        if (menu.slots.size() <= index) return;
        Slot s = menu.slots.get(index);
        if (s.container instanceof Inventory) return;
        boolean roomRight = s.x + 20 + font.width(label) < LEFT_W - 4;
        for (Slot o : menu.slots) {
            if (o != s && !(o.container instanceof Inventory) && o.y == s.y && o.x > s.x && o.x < s.x + 22 + font.width(label)) roomRight = false;
        }
        if (roomRight) {
            g.drawString(font, label, s.x + 21, s.y + 4, 0x404040, false);
        } else {
            g.pose().pushPose();
            g.pose().translate(s.x + 8, s.y + 19, 0);
            g.pose().scale(0.75f, 0.75f, 1);
            g.drawString(font, label, -font.width(label) / 2, 0, 0x404040, false);
            g.pose().popPose();
        }
    }

    // ---------------------------------------------------------------- odds card

    private void renderCard(GuiGraphics g) {
        int x = leftPos + LEFT_W - 2, y = topPos + 4, w = CARD_W - 2, h = imageHeight - 8;
        inset(g, x, y, w, h, 0xFF22222A);
        int tx = x + 6, tw = w - 12, ty = y + 6;
        GrindClientState.Odds o = odds;
        int perfect = bonus(2), good = bonus(1);

        if (o == null || o.target() <= 0) {
            List<FormattedCharSequence> lines = font.split(tr("card.empty"), tw);
            int ly = y + h / 2 - 20 - lines.size() * 5;
            for (FormattedCharSequence line : lines) {
                g.drawString(font, line, tx + (tw - font.width(line)) / 2, ly, C_TEXT, true);
                ly += 10;
            }
            Component hint = tr("timing", pct(perfect), pct(good));
            g.drawString(font, hint, tx + (tw - font.width(hint)) / 2, ly + 6, C_DIM, true);
            reasonLine(g, o, tx, tw, y + h - 26 - 12);
            return;
        }

        g.drawString(font, tr("card.title", o.target()), tx, ty, C_GOLD, true);
        ty += 12;
        stackedBar(g, tx, ty, tw, 8, new int[] {o.success(), o.same(), o.down(), o.brk()},
                new int[] {C_UP, C_SAME, C_DOWN, o.runeOk() ? C_RUNE : C_BREAK});
        ty += 12;
        int cur = Math.max(0, o.target() - 1);
        legend(g, tx, ty, tw, C_UP, tr("odds.up", o.target()), o.success());
        legend(g, tx, ty + 10, tw, C_SAME, tr("odds.same", cur), o.same());
        legend(g, tx, ty + 20, tw, C_DOWN, tr("odds.down", Math.max(0, cur - 1)), o.down());
        legend(g, tx, ty + 30, tw, o.runeOk() ? C_RUNE : C_BREAK, tr(o.runeOk() ? "odds.break_rune" : "odds.break"), o.brk());
        ty += 40;

        double perFail = GearApi.data().grind().failstack().perFail();
        Component fails = o.fails() > 0
                ? tr("fails", o.fails(), pct((int) Math.round(o.fails() * perFail * 10)))
                : tr("fails.none", pct((int) Math.round(perFail * 10)));
        g.drawString(font, fails, tx, ty, C_TEXT, true);
        ty += 10;
        Component rune = o.brk() <= 0 ? tr("rune.safe")
                : o.runeOk() ? tr("rune.ok", Math.max(0, cur - 1)) : tr("rune.none");
        g.drawString(font, rune, tx, ty, o.brk() <= 0 ? C_DIM : o.runeOk() ? C_RUNE : C_BREAK, true);
        ty += 10;
        g.drawString(font, tr("timing", pct(perfect), pct(good)), tx, ty, C_GOLD, true);
        ty += 11;

        // cost row: icon, have/need
        g.drawString(font, tr("cost"), tx, ty + 4, C_DIM, true);
        int cx = tx + font.width(tr("cost")) + 4;
        for (int n = 0; n < o.cost().size(); n++) {
            ItemStack need = o.cost().get(n);
            int have = n < o.have().size() ? o.have().get(n) : 0;
            g.renderItem(need, cx, ty);
            hovers.add(new Hover(cx, ty, need));
            String s = have + "/" + need.getCount();
            g.drawString(font, s, cx + 18, ty + 4, have >= need.getCount() ? C_UP : C_BREAK, true);
            cx += 18 + font.width(s) + 6;
        }
        reasonLine(g, o, tx, tw, y + h - 26 - 12);
    }

    private void reasonLine(GuiGraphics g, GrindClientState.Odds o, int tx, int tw, int y) {
        Component line = error;
        if (line == null && mode == Mode.WAIT_SPIN) line = tr("waiting");
        if (line == null && o != null && o.blockReason() != 0) {
            String key = K + "block." + o.blockReason();
            line = net.minecraft.client.resources.language.I18n.exists(key) ? Component.translatable(key) : tr("block.other", o.blockReason());
        }
        if (line == null) return;
        g.drawString(font, line, tx + (tw - font.width(line)) / 2, y, error != null || mode != Mode.WAIT_SPIN ? C_BREAK : C_DIM, true);
    }

    private void legend(GuiGraphics g, int x, int y, int w, int color, Component label, int permille) {
        g.fill(x, y + 1, x + 6, y + 7, 0xFF000000 | color);
        int c = permille > 0 ? C_TEXT : C_DIM;
        g.drawString(font, label, x + 9, y, c, true);
        String p = pct(permille);
        g.drawString(font, p, x + w - font.width(p), y, permille > 0 ? (0xFF000000 | color) : C_DIM, true);
    }

    private static void stackedBar(GuiGraphics g, int x, int y, int w, int h, int[] parts, int[] colors) {
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF000000);
        g.fill(x, y, x + w, y + h, 0xFF3A3A44);
        int total = 0;
        for (int p : parts) total += Math.max(0, p);
        if (total <= 0) return;
        int at = 0;
        for (int i = 0; i < parts.length; i++) {
            int a = x + Math.round((float) w * at / total);
            at += Math.max(0, parts[i]);
            int b = x + Math.round((float) w * at / total);
            if (b > a) g.fill(a, y, b, y + h, 0xFF000000 | colors[i]);
        }
    }

    // ---------------------------------------------------------------- timing needle

    private long needleMs() {
        return spin == null ? -1 : (now() - spinAt) - spin.readyMs();
    }

    private int sweep() {
        return spin == null || spin.sweepMs() <= 0 ? 550 : spin.sweepMs();
    }

    /** Needle position in permille: starts at the left, one way takes sweepMs, then back. */
    private double posAt(long ms) {
        if (ms <= 0) return 0;
        long s = sweep(), cycle = ms % (2 * s);
        return (cycle < s ? (double) cycle / s : 2 - (double) cycle / s) * 1000;
    }

    /** 2 PERFECT, 1 good, 0 poor. */
    private int tierAt(double pos) {
        int ps = spin.perfectStart(), pe = ps + spin.perfectLen(), gl = spin.goodLen();
        if (pos >= ps && pos < pe) return 2;
        if (pos >= ps - gl && pos < pe + gl) return 1;
        return 0;
    }

    private int barX() { return leftPos + 4 + 12; }
    private int barW() { return imageWidth - 8 - 24; }
    private int barY() { return topPos + 4 + 64; }
    private static final int BAR_H = 20;

    private double shownPos() {
        if (strikeMs >= 0) return posAt(strikeMs);
        if (timedOut) return posAt(spin.timeoutMs());
        return posAt(needleMs());
    }

    private float[] needleXY() {
        return new float[] {barX() + (float) (barW() * shownPos() / 1000), barY() + BAR_H / 2f};
    }

    private void renderSpin(GuiGraphics g) {
        int ox = leftPos + 4, oy = topPos + 4, ow = imageWidth - 8, oh = imageHeight - 8;
        overlayFrame(g, ox, oy, ow, oh);
        int mid = ox + ow / 2;
        Component title = spin.isDouble() ? tr("spin.double", tryTarget) : tr("spin.title", tryTarget);
        g.drawCenteredString(font, title, mid, oy + 8, C_GOLD);
        if (!tryWeapon.isEmpty()) item2x(g, tryWeapon, mid - 16, oy + 22);

        int bx = barX(), bw = barW(), by = barY();
        int ps = spin.perfectStart(), pl = spin.perfectLen(), gl = spin.goodLen();
        int[][] zones = {{0, ps - gl, 0}, {ps - gl, ps, 1}, {ps, ps + pl, 2}, {ps + pl, ps + pl + gl, 1}, {ps + pl + gl, 1000, 0}};
        int[] zoneColor = {0xFF4A2828, 0xFFB8922A, 0xFF3CD25A};
        int[] labelColor = {0xFFC8A0A0, 0xFF2A1E00, 0xFF06280E};
        String[] labelKey = {"zone.poor", "zone.good", "zone.perfect"};
        g.fill(bx - 2, by - 2, bx + bw + 2, by + BAR_H + 2, 0xFF000000);
        long sinceStrike = strikeMs >= 0 ? now() - strikeAt : Long.MAX_VALUE;
        int hitTier = strikeMs >= 0 ? localTier : -1;
        for (int[] z : zones) {
            int a = Math.max(0, Math.min(1000, z[0])), b = Math.max(0, Math.min(1000, z[1]));
            if (b <= a) continue;
            int xa = bx + bw * a / 1000, xb = bx + bw * b / 1000;
            g.fill(xa, by, xb, by + BAR_H, zoneColor[z[2]]);
            if (z[2] == hitTier && sinceStrike < 300) g.fill(xa, by, xb, by + BAR_H, (int) (150 * (1 - sinceStrike / 300f)) << 24 | 0xFFFFFF);
            if (xa > bx) g.fill(xa, by, xa + 1, by + BAR_H, 0x80000000);
            Component label = tr(labelKey[z[2]]);
            float room = xb - xa - 2, tw = font.width(label);
            if (room < tw * 0.5f) continue;
            float s = Math.min(1f, room / tw);
            g.pose().pushPose();
            g.pose().translate((xa + xb) / 2f, by + BAR_H / 2f - 4 * s + 0.5f, 0);
            g.pose().scale(s, s, 1);
            g.drawString(font, label, -font.width(label) / 2, 0, labelColor[z[2]], false);
            g.pose().popPose();
        }

        long el = needleMs();
        boolean ready = el < 0;
        int nx = Math.round(needleXY()[0]);
        int nc = ready ? 0xFF8A8A8A : 0xFFFFFFFF;
        g.fill(nx - 1, by - 5, nx + 1, by + BAR_H + 5, nc);
        g.fill(nx - 3, by - 7, nx + 3, by - 5, nc);
        g.fill(nx - 3, by + BAR_H + 5, nx + 3, by + BAR_H + 7, nc);

        int sy = by + BAR_H + 12;
        Component status;
        int color;
        if (strikeMs >= 0) {
            status = tr("spin.hit", tierName(localTier), pct(bonus(localTier)));
            color = localTier == 2 ? 0xFF3CD25A : localTier == 1 ? 0xFFE8C040 : C_DIM;
        } else if (timedOut) {
            status = tr("spin.slow");
            color = C_BREAK;
        } else if (ready) {
            status = tr("spin.ready");
            color = C_GOLD;
        } else {
            status = tr("spin.go");
            color = C_TEXT;
        }
        if (strikeMs >= 0 && localTier == 2) {
            g.pose().pushPose();
            g.pose().translate(mid, sy, 0);
            g.pose().scale(1.5f, 1.5f, 1);
            g.drawCenteredString(font, status, 0, 0, color);
            g.pose().popPose();
        } else {
            g.drawCenteredString(font, status, mid, sy, color);
        }
        if (strikeMs >= 0 || timedOut) g.drawCenteredString(font, tr("spin.rolling"), mid, sy + 16, C_DIM);
        else if (base != null) {
            g.drawCenteredString(font, tr("spin.odds", pct(eff(base, 0)[0]), pct(eff(base, bonus(1))[0]), pct(eff(base, bonus(2))[0])),
                    mid, sy + 16, C_DIM);
        }
    }

    // ---------------------------------------------------------------- result

    private void renderResult(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        GrindClientState.Result r = result;
        int ox = leftPos + 4, oy = topPos + 4, ow = imageWidth - 8, oh = imageHeight - 8;
        overlayFrame(g, ox, oy, ow, oh);
        int color = outcomeColor(r.outcome());

        if (!tryWeapon.isEmpty()) {
            item2x(g, tryWeapon, ox + 12, oy + 10);
            if (r.outcome() == 4) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 300);
                g.fill(ox + 12, oy + 10, ox + 44, oy + 42, 0xC0300808);
                g.pose().popPose();
            }
        }
        g.pose().pushPose();
        g.pose().translate(ox + 52, oy + 10, 0);
        g.pose().scale(2, 2, 1);
        g.drawString(font, tr("outcome." + r.outcome()), 0, 0, 0xFF000000 | color, true);
        g.pose().popPose();
        Component weaponName = tryWeapon.isEmpty() ? Component.literal("?") : tryWeapon.getHoverName();
        Component detail = switch (r.outcome()) {
            case 0 -> tr("detail.0", r.level());
            case 1 -> tr("detail.1", r.level(), r.fails());
            case 2 -> tr("detail.2", r.level(), r.fails());
            case 3 -> tr("detail.3", r.level());
            case 4 -> tr("detail.4", weaponName);
            default -> tr("detail.5", r.level());
        };
        g.drawString(font, detail, ox + 52, oy + 30, C_TEXT, true);

        int ly = oy + 48, tw = ow - 24;
        int bonus = bonus(r.ringTier());
        Component rolled = tr("outcome." + r.outcome());
        Component why;
        if (base == null) {
            why = tr("why.unknown", tierName(r.ringTier()), rolled);
        } else {
            int[] e = eff(base, bonus);
            boolean struck = strikeMs >= 0;
            why = struck ? tr("why", tierName(r.ringTier()), pct(bonus), pct(e[0]), rolled) : tr("why.none", pct(e[0]), rolled);
        }
        for (FormattedCharSequence line : font.split(why, tw)) {
            g.drawString(font, line, ox + 12, ly, C_TEXT, true);
            ly += 10;
        }
        if (base != null) {
            int[] e = eff(base, bonus);
            Component line = base.dbl()
                    ? tr("odds.line.double", pct(e[0]), pct(e[1]), pct(e[3]))
                    : tr("odds.line", pct(e[0]), pct(e[1]), pct(e[2]), pct(e[3]));
            g.drawString(font, line, ox + 12, ly, C_DIM, true);
            ly += 10;
        }
        if (strikeMs >= 0 && localTier > r.ringTier()) {
            g.drawString(font, tr("why.late"), ox + 12, ly, C_DOWN, true);
            ly += 10;
        }
        if (r.outcome() == 4) {
            if (r.gemsOut() + r.gemsLost() > 0) {
                g.drawString(font, tr("gems", r.gemsOut(), r.gemsLost()), ox + 12, ly, 0xFF55FFEE, true);
                ly += 10;
            }
            if (!r.remnant().isEmpty()) {
                Component label = tr("remnant");
                g.drawString(font, label, ox + 12, ly + 4, C_TEXT, true);
                int ix = ox + 12 + font.width(label) + 4;
                for (ItemStack s : r.remnant()) {
                    g.renderItem(s, ix, ly);
                    g.renderItemDecorations(font, s, ix, ly);
                    hovers.add(new Hover(ix, ly, s));
                    ix += 18;
                }
            }
        }

        if (offerLive()) {
            int bx = ox + 8, bw = ow - 16, by = oy + oh - 60, bh = 56;
            g.fill(bx, by, bx + bw, by + bh, 0xFF000000 | C_GOLD);
            g.fill(bx + 1, by + 1, bx + bw - 1, by + bh - 1, 0xFF2A2230);
            g.drawCenteredString(font, tr("dbl.title", r.level() + 1), ox + ow / 2, by + 4, C_GOLD);
            g.drawCenteredString(font, tr("dbl.odds", pct(r.dblSuccess()), pct(r.dblBreak()), r.dblNothingLevel()),
                    ox + ow / 2, by + 15, C_TEXT);
            float left = 1 - (now() - resultAt) / (float) offerMs();
            int barW = Math.round((bw - 8) * Math.max(0, left));
            g.fill(bx + 4, by + 26, bx + 4 + barW, by + 28, 0xFF000000 | C_GOLD);
            doubleBtn.render(g, mouseX, mouseY, partialTick);
            walkBtn.render(g, mouseX, mouseY, partialTick);
        } else {
            continueBtn.render(g, mouseX, mouseY, partialTick);
        }
    }

    // ---------------------------------------------------------------- odds helpers

    /** Timing bonus in permille for tier 0 poor, 1 good, 2 PERFECT, capped at max_bonus. */
    private static int bonus(int tier) {
        GearData.Needle n = GearApi.data().grind().needle();
        double pc = tier == 2 ? n.perfect().bonus() : tier == 1 ? n.good().bonus() : 0;
        return (int) Math.round(Math.max(0, Math.min(pc, n.maxBonus())) * 10);
    }

    /**
     * Odds with a timing bonus, for display: success + bonus, capped at 100 % - break; the bonus eats "stays" first,
     * then "down". Returns {success, same (or nothing), down, break}.
     */
    private static int[] eff(Base b, int bonus) {
        int s = Math.max(b.success(), Math.min(b.success() + bonus, 1000 - b.brk()));
        if (b.dbl()) return new int[] {s, Math.max(0, 1000 - s - b.brk()), 0, b.brk()};
        int extra = s - b.success();
        int same = b.same() - Math.min(extra, b.same());
        int down = Math.max(0, b.down() - Math.max(0, extra - b.same()));
        return new int[] {s, same, down, b.brk()};
    }

    private long offerMs() {
        return Math.max(1, GearApi.data().grind().dbl().offerTicks()) * 50L;
    }

    private Component tierName(int tier) {
        return tr(tier == 2 ? "zone.perfect" : tier == 1 ? "zone.good" : "zone.poor");
    }

    private static int outcomeColor(int outcome) {
        return switch (outcome) {
            case 0 -> C_UP;
            case 1 -> C_SAME;
            case 2 -> C_DOWN;
            case 3 -> C_RUNE;
            case 4 -> C_BREAK;
            default -> C_NOTHING;
        };
    }

    static String pct(int permille) {
        return permille % 10 == 0 ? permille / 10 + " %" : String.format(Locale.ROOT, "%.1f %%", permille / 10.0);
    }

    private static Component tr(String key, Object... args) {
        return Component.translatable(K + key, args);
    }

    private static long now() {
        return System.nanoTime() / 1_000_000L;
    }

    // ---------------------------------------------------------------- drawing helpers

    /** Vanilla-style raised grey panel. */
    private static void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x + 1, y, x + w - 1, y + h, 0xFF000000);
        g.fill(x, y + 1, x + w, y + h - 1, 0xFF000000);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFFFFFFFF);
        g.fill(x + 3, y + 3, x + w - 1, y + h - 1, 0xFF555555);
        g.fill(x + 3, y + 3, x + w - 3, y + h - 3, 0xFFC6C6C6);
    }

    private static void inset(GuiGraphics g, int x, int y, int w, int h, int body) {
        g.fill(x, y, x + w, y + h, 0xFF373737);
        g.fill(x + 1, y + 1, x + w, y + h, 0xFFFFFFFF);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, body);
    }

    private static void slotFrame(GuiGraphics g, int x, int y) {
        g.fill(x - 1, y - 1, x + 17, y + 17, 0xFF373737);
        g.fill(x, y, x + 17, y + 17, 0xFFFFFFFF);
        g.fill(x, y, x + 16, y + 16, 0xFF8B8B8B);
    }

    private static void overlayFrame(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, 0xFF0C0C10);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF1C1C24);
    }

    private static void item2x(GuiGraphics g, ItemStack stack, int x, int y) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(2, 2, 1);
        g.renderItem(stack, 0, 0);
        g.pose().popPose();
    }
}
