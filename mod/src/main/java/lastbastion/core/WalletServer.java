package lastbastion.core;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

/** Server half of the wallet: the only place that moves coins between the inventory and the wallet. */
public final class WalletServer {
    private static final Logger LOG = LogUtils.getLogger();
    /** Most coins one withdraw request may ask for (the client asks for 1 or 10). */
    public static final int MAX_WITHDRAW = 64;
    /** Main inventory: hotbar 0-8 and the 27 slots above it. Withdrawn coins only go here. */
    private static final int MAIN_SLOTS = Inventory.INVENTORY_SIZE;

    private WalletServer() {}

    public static Wallet get(ServerPlayer player) {
        return player.getData(LastBastionCore.WALLET);
    }

    public static int count(ServerPlayer player, String coin) {
        return get(player).count(coin);
    }

    /** Called by the payload handler (and by the AI tests with a made-up payload). */
    public static void handle(ServerPlayer player, WalletActionPayload payload) {
        if (!player.isAlive() || player.isSpectator()) return;
        if (payload.deposit()) deposit(player);
        else if (Coins.isCoin(payload.coin()) && payload.amount() >= 1 && payload.amount() <= MAX_WITHDRAW) withdraw(player, payload.coin(), payload.amount());
        sync(player);
    }

    /** Every coin of every type from the whole inventory (main, armor, offhand) into the wallet. Returns the number of coins moved. */
    public static int deposit(ServerPlayer player) {
        Inventory inv = player.getInventory();
        Wallet wallet = get(player);
        int moved = 0;
        for (int slot = 0; slot < inv.getContainerSize(); slot++) {
            ItemStack stack = inv.getItem(slot);
            if (stack.isEmpty()) continue;
            String id = Coins.idOf(stack);
            if (!Coins.isCoin(id)) continue;
            long room = (long) Integer.MAX_VALUE - wallet.count(id);
            int take = (int) Math.min(stack.getCount(), room);
            if (take <= 0) continue;
            wallet = wallet.with(id, wallet.count(id) + take);
            stack.shrink(take);
            if (stack.isEmpty()) inv.setItem(slot, ItemStack.EMPTY);
            moved += take;
        }
        if (moved > 0) {
            player.setData(LastBastionCore.WALLET, wallet);
            inv.setChanged();
            player.containerMenu.broadcastChanges();
        }
        return moved;
    }

    /** Up to amount coins of one type into the main inventory, never more than fit and never dropped. Returns the number moved. */
    public static int withdraw(ServerPlayer player, String coin, int amount) {
        Item item = Coins.item(coin);
        Wallet wallet = get(player);
        int want = Math.min(amount, wallet.count(coin));
        if (item == Items.AIR || want <= 0) return 0;
        Inventory inv = player.getInventory();
        int left = want;
        ItemStack probe = new ItemStack(item);
        // First top up stacks of the same coin, then use empty slots.
        for (int slot = 0; slot < MAIN_SLOTS && left > 0; slot++) {
            ItemStack stack = inv.getItem(slot);
            if (stack.isEmpty() || !ItemStack.isSameItemSameComponents(stack, probe)) continue;
            int add = Math.min(left, inv.getMaxStackSize(stack) - stack.getCount());
            if (add <= 0) continue;
            stack.grow(add);
            left -= add;
        }
        for (int slot = 0; slot < MAIN_SLOTS && left > 0; slot++) {
            if (!inv.getItem(slot).isEmpty()) continue;
            int add = Math.min(left, inv.getMaxStackSize(probe));
            inv.setItem(slot, new ItemStack(item, add));
            left -= add;
        }
        int moved = want - left;
        if (moved > 0) {
            player.setData(LastBastionCore.WALLET, wallet.with(coin, wallet.count(coin) - moved));
            inv.setChanged();
            player.containerMenu.broadcastChanges();
        }
        return moved;
    }

    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new WalletSyncPayload(get(player).coins()));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) sync(player);
    }

    /** /lb wallet <player> (read, for support) and /lb wallet <player> <coin> <count> (set, for tests and refunds). Ops only. */
    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        var coinArg = Commands.argument("coin", com.mojang.brigadier.arguments.StringArgumentType.word())
                .suggests((ctx, builder) -> {
                    Coins.IDS.forEach(id -> builder.suggest(id.substring(id.indexOf(':') + 1)));
                    return builder.buildFuture();
                });
        event.getDispatcher().register(Commands.literal("lb")
                .then(Commands.literal("wallet").requires(source -> source.hasPermission(2))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(WalletServer::read)
                                .then(coinArg.then(Commands.argument("count", IntegerArgumentType.integer(0))
                                        .executes(WalletServer::set))))));
    }

    private static int read(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
        Wallet wallet = get(player);
        StringBuilder text = new StringBuilder("Wallet of ").append(player.getGameProfile().getName()).append(':');
        int total = 0;
        for (String id : Coins.IDS) {
            text.append(' ').append(wallet.count(id)).append(' ').append(id.substring(id.indexOf(':') + 1)).append(',');
            total += wallet.count(id);
        }
        for (var entry : wallet.coins().entrySet()) {
            if (!Coins.isCoin(entry.getKey())) text.append(' ').append(entry.getValue()).append(' ').append(entry.getKey()).append(" (unknown),");
        }
        String line = text.substring(0, text.length() - 1);
        ctx.getSource().sendSuccess(() -> Component.literal(line), false);
        return total;
    }

    private static int set(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
        String name = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "coin");
        String id = name.contains(":") ? name : "lastbastion:" + name;
        int count = IntegerArgumentType.getInteger(ctx, "count");
        if (!Coins.isCoin(id)) {
            ctx.getSource().sendFailure(Component.literal("Not a coin: " + name + " (" + String.join(", ", Coins.IDS) + ")"));
            return 0;
        }
        int before = count(player, id);
        player.setData(LastBastionCore.WALLET, get(player).with(id, count));
        sync(player);
        LOG.info("Wallet of {}: {} set from {} to {} by {}", player.getGameProfile().getName(), id, before, count, ctx.getSource().getTextName());
        ctx.getSource().sendSuccess(() -> Component.literal("Wallet of " + player.getGameProfile().getName() + ": " + id + " " + before + " -> " + count), true);
        return count;
    }
}
