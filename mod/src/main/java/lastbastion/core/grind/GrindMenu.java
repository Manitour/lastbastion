package lastbastion.core.grind;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import lastbastion.core.gear.GearApi;
import lastbastion.core.gear.GearData;
import lastbastion.core.gear.WeaponData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Bastion Grindstone menu. Slots: 0 weapon, 1 protection rune, then the player inventory (2..28) and hotbar (29..37).
 * No block inventory: both slots go back to the player on close. Layout: GUI 176 x 222, player inventory at (8, 140),
 * hotbar at (8, 198), weapon slot at ({@link #WEAPON_X}, {@link #WEAPON_Y}), rune slot at ({@link #RUNE_X}, {@link #RUNE_Y}).
 * <p>
 * Server: the spin and double-or-nothing state lives only here (rules: slices/FORGE-grind.md).
 * Client: {@link #state()} (synced data slot) and the last payloads ({@link #odds()}, {@link #spin()}, {@link #result()});
 * {@link #clientVersion()} grows with each payload, {@link #setClientListener} is called after each one.
 */
public class GrindMenu extends AbstractContainerMenu {
    public static final int WEAPON = 0, RUNE = 1;
    public static final int WEAPON_X = 26, WEAPON_Y = 26, RUNE_X = 26, RUNE_Y = 58, INV_X = 8, INV_Y = 140, HOTBAR_Y = 198;
    /** Menu states (synced): free slots · needle running, both slots locked · double-or-nothing offer, weapon can only be taken (= walk away). */
    public static final int IDLE = 0, SPIN = 1, OFFER = 2;
    public static final Component TITLE = Component.translatable("lastbastion_core.grind.title");

    private final ContainerLevelAccess access;
    private final ServerPlayer player; // null on the client
    private final DataSlot state = DataSlot.standalone();
    private final SimpleContainer box = new SimpleContainer(2) {
        @Override
        public void setChanged() {
            super.setChanged();
            GrindMenu.this.slotsChanged(this);
        }
    };

    // server state
    private long lastTick = Long.MIN_VALUE;
    private boolean acting;
    private GrindNet.GrindOddsPayload sentOdds;
    private GrindNet.GrindSpinPayload spin; // server: the running spin; client: the last spin
    private int graceMs;
    private long spinTick, spinStartMs;
    private List<ItemStack> paid = List.of(); // materials of the paid try that started this try or chain
    private ItemStack locked = ItemStack.EMPTY; // the weapon object during a spin or an offer
    private long offerUntil;
    private int chainStart, chainLinks;

    // client state
    private GrindNet.GrindOddsPayload odds;
    private GrindNet.GrindResultPayload result;
    private int clientVersion;
    private Runnable clientListener;

    /** Client constructor (MenuType factory). */
    public GrindMenu(int id, Inventory inv) {
        this(id, inv, ContainerLevelAccess.NULL);
    }

    public GrindMenu(int id, Inventory inv, ContainerLevelAccess access) {
        super(GrindInit.MENU.get(), id);
        this.access = access;
        this.player = inv.player instanceof ServerPlayer sp ? sp : null;
        addSlot(new Slot(box, WEAPON, WEAPON_X, WEAPON_Y) {
            @Override
            public boolean mayPlace(ItemStack s) {
                return state.get() == IDLE && GearApi.isWeapon(s);
            }

            @Override
            public boolean mayPickup(Player p) {
                return state.get() != SPIN;
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        addSlot(new Slot(box, RUNE, RUNE_X, RUNE_Y) {
            @Override
            public boolean mayPlace(ItemStack s) {
                return state.get() != SPIN && s.is(GearApi.PROTECTION_RUNES);
            }

            @Override
            public boolean mayPickup(Player p) {
                return state.get() != SPIN;
            }
        });
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + r * 9 + 9, INV_X + c * 18, INV_Y + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, INV_X + c * 18, HOTBAR_Y));
        addDataSlot(state);
    }

    public static MenuProvider provider(Level level, BlockPos pos) {
        return new SimpleMenuProvider((id, inv, p) -> new GrindMenu(id, inv, ContainerLevelAccess.create(level, pos)), TITLE);
    }

    // ---------------------------------------------------------------- shared

    public int state() {
        return state.get();
    }

    public Container container() {
        return box;
    }

    @Override
    public boolean stillValid(Player p) {
        return stillValid(access, p, GrindInit.GRINDSTONE.get());
    }

    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(p)) return ItemStack.EMPTY;
        ItemStack s = slot.getItem();
        ItemStack copy = s.copy();
        if (index < 2) {
            if (!moveItemStackTo(s, 2, 38, true)) return ItemStack.EMPTY;
        } else if (state.get() != SPIN && s.is(GearApi.PROTECTION_RUNES)) {
            if (!moveItemStackTo(s, RUNE, RUNE + 1, false)) return ItemStack.EMPTY;
        } else if (!slots.get(WEAPON).hasItem() && slots.get(WEAPON).mayPlace(s)) {
            if (!moveItemStackTo(s, WEAPON, WEAPON + 1, false)) return ItemStack.EMPTY;
        } else if (index < 29) {
            if (!moveItemStackTo(s, 29, 38, false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(s, 2, 29, false)) return ItemStack.EMPTY;
        if (s.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (s.getCount() == copy.getCount()) return ItemStack.EMPTY;
        slot.onTake(p, s);
        return copy;
    }

    @Override
    public void broadcastChanges() {
        if (player != null && !acting) serverTick();
        super.broadcastChanges();
    }

    @Override
    public void removed(Player p) {
        if (player != null && p == player) {
            // closing counts as a strike without bonus: the roll always happens; an open offer is walked away from
            if (state.get() == SPIN) resolve(GrindRoll.POOR, Strike.CLOSED);
            if (state.get() == OFFER) walkAway();
            super.removed(p);
            clearContainer(p, box);
        } else super.removed(p);
    }

    // ---------------------------------------------------------------- server: odds card

    private static GearData.Grind grindData() {
        return GearApi.data().grind();
    }

    /** The odds card for the current slots and inventory (server only; also used by tests). */
    public GrindNet.GrindOddsPayload computeOdds() {
        GearData.Grind g = grindData();
        ItemStack w = box.getItem(WEAPON);
        boolean runeOk = box.getItem(RUNE).is(GearApi.PROTECTION_RUNES);
        byte reason = GrindNet.GrindOddsPayload.OK;
        if (w.isEmpty()) reason = GrindNet.GrindOddsPayload.NO_WEAPON;
        else if (!GearApi.isWeapon(w)) reason = GrindNet.GrindOddsPayload.NOT_WEAPON;
        else if (g.levels().isEmpty()) reason = GrindNet.GrindOddsPayload.NO_DATA;
        WeaponData d = GearApi.get(w);
        if (reason == GrindNet.GrindOddsPayload.OK && d.level() >= WeaponData.MAX_LEVEL) reason = GrindNet.GrindOddsPayload.MAX_LEVEL;
        if (reason != GrindNet.GrindOddsPayload.OK) {
            if (state.get() != IDLE) reason = GrindNet.GrindOddsPayload.BUSY;
            return new GrindNet.GrindOddsPayload(0, 0, 0, 0, 0, d.fails(), runeOk, List.of(), List.of(), reason);
        }
        int target = d.level() + 1;
        GrindRoll.Odds o = GrindRoll.odds(g, target, d.fails(), 0);
        List<ItemStack> cost = new ArrayList<>();
        List<Integer> have = new ArrayList<>();
        for (GearData.Cost c : g.level(target).cost()) {
            int n = count(c);
            cost.add(costStack(c));
            have.add(n);
            if (n < c.count()) reason = GrindNet.GrindOddsPayload.NO_MATERIALS;
        }
        if (state.get() != IDLE) reason = GrindNet.GrindOddsPayload.BUSY;
        return new GrindNet.GrindOddsPayload(target, o.success(), o.same(), o.down(), o.brk(), d.fails(), runeOk, cost, have, reason);
    }

    private int count(GearData.Cost c) {
        Inventory inv = player.getInventory();
        int n = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty() && s.is(c.tag())) n += s.getCount();
        }
        return n;
    }

    /** The item of the tag the player has most of, else the tag's first item; count = needed. */
    private ItemStack costStack(GearData.Cost c) {
        Inventory inv = player.getInventory();
        java.util.Map<Item, Integer> held = new java.util.HashMap<>();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty() && s.is(c.tag())) held.merge(s.getItem(), s.getCount(), Integer::sum);
        }
        Item best = held.entrySet().stream().max(java.util.Map.Entry.comparingByValue()).map(java.util.Map.Entry::getKey).orElse(null);
        if (best == null) {
            var tag = BuiltInRegistries.ITEM.getTag(c.tag());
            if (tag.isPresent() && tag.get().size() > 0) best = tag.get().get(0).value();
        }
        return best == null ? ItemStack.EMPTY : new ItemStack(best, Math.max(1, c.count()));
    }

    private List<ItemStack> takeMaterials(List<GearData.Cost> costs) {
        List<ItemStack> taken = new ArrayList<>();
        Inventory inv = player.getInventory();
        for (GearData.Cost c : costs) {
            int need = c.count();
            for (int i = 0; i < inv.getContainerSize() && need > 0; i++) {
                ItemStack s = inv.getItem(i);
                if (s.isEmpty() || !s.is(c.tag())) continue;
                int n = Math.min(need, s.getCount());
                taken.add(s.copyWithCount(n));
                s.shrink(n);
                need -= n;
            }
        }
        inv.setChanged();
        return taken;
    }

    // ---------------------------------------------------------------- server: per tick

    private void serverTick() {
        long now = player.server.getTickCount();
        if (now == lastTick) return;
        lastTick = now;
        if (state.get() == SPIN && serverElapsedMs() > spin.timeoutMs() + Math.max(ping(), 50) + graceMs) resolve(GrindRoll.POOR, Strike.TIMEOUT);
        if (state.get() == OFFER && (box.getItem(WEAPON) != locked || locked.isEmpty() || now > offerUntil)) walkAway(); // taking it empties the same stack object (count 0)
        GrindNet.GrindOddsPayload o = computeOdds();
        if (!o.sameAs(sentOdds)) {
            sentOdds = o;
            PacketDistributor.sendToPlayer(player, o);
        }
    }

    private int ping() {
        return player.connection == null ? 0 : player.connection.latency();
    }

    /** ms since the needle started moving on the server clock (ticks x 50, minus the ready pause); negative before. */
    public long serverElapsedMs() {
        // real milliseconds, not ticks x 50: the client measures real time, and a lagging server runs fewer ticks
        return spin == null ? Long.MIN_VALUE / 2 : net.minecraft.Util.getMillis() - spinStartMs - spin.readyMs();
    }

    // ---------------------------------------------------------------- server: actions (payloads)

    /** Grind button. */
    public void start(ServerPlayer p) {
        if (p != player || state.get() != IDLE) return;
        GrindNet.GrindOddsPayload o = computeOdds();
        if (o.blockReason() != GrindNet.GrindOddsPayload.OK) {
            sentOdds = o;
            PacketDistributor.sendToPlayer(player, o);
            return;
        }
        acting = true;
        try {
            paid = takeMaterials(grindData().level(o.target()).cost());
            locked = box.getItem(WEAPON);
            beginSpin(false);
        } finally {
            acting = false;
        }
    }

    private void beginSpin(boolean dbl) {
        GearData.Needle n = grindData().needle();
        int perfectLen = Math.max(0, Math.min(1000, n.perfect().size()));
        int goodLen = Math.max(0, Math.min((1000 - perfectLen) / 2, n.good().size()));
        int start = GrindRoll.perfectStart(perfectLen, goodLen, player.getRandom());
        spin = new GrindNet.GrindSpinPayload(Math.max(1, n.sweepMs()), Math.max(0, n.readyMs()), start, perfectLen, goodLen, Math.max(0, n.timeoutMs()), dbl);
        graceMs = Math.max(0, n.graceMs());
        spinTick = player.server.getTickCount();
        spinStartMs = net.minecraft.Util.getMillis();
        state.set(SPIN);
        PacketDistributor.sendToPlayer(player, spin);
        sound(SoundEvents.GRINDSTONE_USE, 1f, dbl ? 1.3f : 1f);
    }

    /** Strike: elapsedMs is the client's time since the needle started; judged against the server clock. */
    public void strike(ServerPlayer p, int elapsedMs) {
        if (p != player || state.get() != SPIN) return;
        boolean ok = GrindRoll.strikeValid(elapsedMs, serverElapsedMs(), ping(), graceMs, spin.timeoutMs());
        byte grade = ok ? GrindRoll.grade(GrindRoll.needleAt(spin.sweepMs(), elapsedMs), spin.perfectStart(), spin.perfectLen(), spin.goodLen()) : GrindRoll.POOR;
        resolve(grade, ok ? Strike.HIT : Strike.REJECTED);
    }

    /** Double or nothing: accept = new spin (no materials), else walk away. */
    public void answerDouble(ServerPlayer p, boolean accept) {
        if (p != player || state.get() != OFFER) return;
        if (!accept || box.getItem(WEAPON) != locked || locked.isEmpty() || GearApi.get(locked).level() >= WeaponData.MAX_LEVEL) {
            walkAway();
            return;
        }
        acting = true;
        try {
            beginSpin(true);
        } finally {
            acting = false;
        }
    }

    private void walkAway() {
        state.set(IDLE);
        locked = ItemStack.EMPTY;
        chainLinks = 0;
    }

    private enum Strike { HIT, REJECTED, TIMEOUT, CLOSED }

    // ---------------------------------------------------------------- server: roll and result

    private void resolve(byte grade, Strike how) {
        acting = true;
        try {
            boolean dbl = spin.isDouble();
            ItemStack w = box.getItem(WEAPON);
            if (w != locked || w.isEmpty()) { // cannot happen through the slots; never roll on another item
                walkAway();
                return;
            }
            if (dbl) resolveDouble(w, grade, how);
            else resolveNormal(w, grade, how);
        } finally {
            acting = false;
        }
    }

    private void resolveNormal(ItemStack w, byte grade, Strike how) {
        GearData.Grind g = grindData();
        WeaponData d = GearApi.get(w);
        int target = d.level() + 1;
        ItemStack runeStack = box.getItem(RUNE);
        boolean rune = runeStack.is(GearApi.PROTECTION_RUNES);
        int bonus = GrindRoll.gradeBonus(g, grade);
        GrindRoll.Odds odds = GrindRoll.odds(g, target, d.fails(), bonus);
        byte out = GrindRoll.roll(g, target, d.fails(), bonus, rune, player.getRandom());
        if (rune && (out == GrindRoll.SAVED || !g.rune().onlyOnSave())) {
            runeStack.shrink(1);
            box.setChanged();
        }
        Component name = w.getDisplayName();
        int failsUp = Math.min(d.fails() + 1, Math.max(d.fails(), g.failstack().max()));
        int level = d.level(), fails = d.fails(), gemsOut = 0, gemsLost = 0;
        List<ItemStack> remnant = List.of();
        switch (out) {
            case GrindRoll.SUCCESS -> {
                level = target;
                fails = 0;
            }
            case GrindRoll.STAYS -> fails = failsUp;
            case GrindRoll.DOWN, GrindRoll.SAVED -> {
                level = Math.max(0, d.level() - 1);
                fails = failsUp;
            }
            default -> { // BREAK
                int[] gems = new int[2];
                remnant = shatter(w, g, gems);
                gemsOut = gems[0];
                gemsLost = gems[1];
            }
        }
        if (out != GrindRoll.BREAK) {
            GearApi.set(w, d.withLevel(level).withFails(fails));
            box.setChanged();
        }
        boolean offer = out == GrindRoll.SUCCESS && level < WeaponData.MAX_LEVEL && g.dbl().maxChain() > 0 && g.dbl().offerTicks() > 0;
        finish(out, grade, how, odds.success(), target, d.level(), level, fails, name, gemsOut, gemsLost, remnant, offer, d.level(), 0);
    }

    private void resolveDouble(ItemStack w, byte grade, Strike how) {
        GearData.Grind g = grindData();
        WeaponData d = GearApi.get(w);
        int target = d.level() + 1;
        int bonus = GrindRoll.gradeBonus(g, grade);
        GrindRoll.Odds odds = GrindRoll.doubleOdds(g, target, chainLinks, bonus);
        byte out = GrindRoll.rollDouble(g, target, chainLinks, bonus, player.getRandom());
        Component name = w.getDisplayName();
        int level = d.level(), gemsOut = 0, gemsLost = 0;
        List<ItemStack> remnant = List.of();
        if (out == GrindRoll.SUCCESS) {
            level = target;
            chainLinks++;
        } else if (out == GrindRoll.NOTHING) {
            level = chainStart;
        } else {
            int[] gems = new int[2];
            remnant = shatter(w, g, gems);
            gemsOut = gems[0];
            gemsLost = gems[1];
        }
        if (out != GrindRoll.BREAK) {
            GearApi.set(w, d.withLevel(level));
            box.setChanged();
        }
        boolean offer = out == GrindRoll.SUCCESS && level < WeaponData.MAX_LEVEL && chainLinks < g.dbl().maxChain();
        finish(out, grade, how, odds.success(), target, d.level(), level, d.fails(), name, gemsOut, gemsLost, remnant, offer, chainStart, chainLinks);
    }

    /** Break: weapon gone, gems pop at break.gem_pop, refund of the paid materials; all to the inventory, else dropped at the block. */
    private List<ItemStack> shatter(ItemStack w, GearData.Grind g, int[] gems) {
        int before = GearApi.gemCount(w);
        List<ItemStack> popped = GearApi.popGems(w, player.getRandom(), (float) (g.brk().gemPop() / 100.0));
        gems[0] = popped.size();
        gems[1] = Math.max(0, before - popped.size());
        box.setItem(WEAPON, ItemStack.EMPTY);
        int total = 0;
        for (ItemStack s : paid) total += s.getCount();
        int back = Math.min(total, Math.max(g.brk().refundMin(), (int) Math.floor(total * g.brk().refund() / 100.0)));
        List<ItemStack> remnant = new ArrayList<>();
        for (ItemStack s : paid) {
            if (back <= 0) break;
            int n = Math.min(back, s.getCount());
            remnant.add(s.copyWithCount(n));
            back -= n;
        }
        for (ItemStack s : popped) give(s.copy());
        for (ItemStack s : remnant) give(s.copy());
        return remnant;
    }

    private void give(ItemStack s) {
        if (s.isEmpty()) return;
        if (!player.hasDisconnected() && player.isAlive()) player.getInventory().add(s);
        if (s.isEmpty()) return;
        access.execute((level, pos) -> Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, s));
        if (!s.isEmpty()) player.drop(s, false); // no block known (ContainerLevelAccess.NULL)
    }

    private void finish(byte out, byte grade, Strike how, int chance, int target, int from, int level, int fails, Component name,
                        int gemsOut, int gemsLost, List<ItemStack> remnant, boolean offer, int nothingLevel, int links) {
        GearData.Grind g = grindData();
        GrindRoll.Odds next = GrindRoll.Odds.NONE;
        if (offer) {
            if (!spin.isDouble()) {
                chainStart = nothingLevel;
                chainLinks = 0;
            }
            next = GrindRoll.doubleOdds(g, level + 1, chainLinks, 0);
            offerUntil = player.server.getTickCount() + g.dbl().offerTicks();
            state.set(OFFER);
        } else {
            state.set(IDLE);
            chainLinks = 0;
        }
        PacketDistributor.sendToPlayer(player, new GrindNet.GrindResultPayload(out, level, fails, grade, gemsOut, gemsLost, List.copyOf(remnant),
                offer, next.success(), next.brk(), offer ? chainStart : 0));
        player.sendSystemMessage(why(out, grade, how, GrindRoll.gradeBonus(g, grade), chance, spin.isDouble()));
        if (target >= g.announceFrom()) {
            GearApi.announce(player.server, Component.translatable("lastbastion_core.grind.announce." + out,
                    player.getDisplayName(), name, target, level).withStyle(out == GrindRoll.SUCCESS ? ChatFormatting.GOLD : ChatFormatting.GRAY));
        }
        switch (out) {
            case GrindRoll.SUCCESS -> {
                sound(SoundEvents.ANVIL_USE, 0.8f, 1.2f);
                sound(SoundEvents.PLAYER_LEVELUP, 0.7f, 0.8f + level * 0.08f);
            }
            case GrindRoll.STAYS -> sound(SoundEvents.GRINDSTONE_USE, 0.8f, 0.6f);
            case GrindRoll.DOWN, GrindRoll.NOTHING -> sound(SoundEvents.ANVIL_LAND, 0.6f, 0.7f);
            case GrindRoll.SAVED -> {
                sound(SoundEvents.AMETHYST_BLOCK_BREAK, 1f, 0.8f);
                sound(SoundEvents.ANVIL_LAND, 0.5f, 0.7f);
            }
            default -> {
                sound(SoundEvents.ITEM_BREAK, 1f, 0.6f);
                sound(SoundEvents.ANVIL_DESTROY, 1f, 0.8f);
            }
        }
        if (out == GrindRoll.SUCCESS && level >= WeaponData.MAX_LEVEL && !locked.isEmpty() && box.getItem(WEAPON) == locked) {
            GearApi.recordMax(player, box.getItem(WEAPON));
            box.setChanged();
        }
        if (!offer) locked = ItemStack.EMPTY;
        sentOdds = null; // card after the result, even when the numbers look alike
    }

    /** "PERFECT timing (+10 %) → success had 58 %, rolled SUCCESS". */
    private static Component why(byte out, byte grade, Strike how, int bonus, int chance, boolean dbl) {
        String g = switch (how) {
            case HIT -> "lastbastion_core.grind.grade." + grade;
            case REJECTED -> "lastbastion_core.grind.grade.rejected";
            case TIMEOUT -> "lastbastion_core.grind.grade.timeout";
            case CLOSED -> "lastbastion_core.grind.grade.closed";
        };
        return Component.translatable(dbl ? "lastbastion_core.grind.why_double" : "lastbastion_core.grind.why",
                Component.translatable(g), percent(bonus), percent(chance), Component.translatable("lastbastion_core.grind.outcome." + out));
    }

    static String percent(int permille) {
        return permille % 10 == 0 ? Integer.toString(permille / 10) : String.format(Locale.ROOT, "%.1f", permille / 10.0);
    }

    private void sound(SoundEvent e, float vol, float pitch) {
        access.execute((level, pos) -> level.playSound(null, pos, e, SoundSource.BLOCKS, vol, pitch));
    }

    // ---------------------------------------------------------------- client

    public GrindNet.GrindOddsPayload odds() {
        return odds;
    }

    public GrindNet.GrindSpinPayload spin() {
        return spin;
    }

    public GrindNet.GrindResultPayload result() {
        return result;
    }

    public int clientVersion() {
        return clientVersion;
    }

    /** For the screen: called on the client main thread after each grind payload. */
    public void setClientListener(Runnable r) {
        clientListener = r;
    }

    void clientReceive(Object payload) {
        if (payload instanceof GrindNet.GrindOddsPayload o) odds = o;
        else if (payload instanceof GrindNet.GrindSpinPayload s) spin = s;
        else if (payload instanceof GrindNet.GrindResultPayload r) result = r;
        clientVersion++;
        if (clientListener != null) clientListener.run();
    }
}
