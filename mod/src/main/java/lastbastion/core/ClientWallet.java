package lastbastion.core;

import java.util.Map;

/** The client's copy of its own wallet. Plain Java on purpose: the payload handler is registered on both sides. */
public final class ClientWallet {
    private static volatile Map<String, Integer> coins = Map.of();

    private ClientWallet() {}

    public static void set(Map<String, Integer> next) {
        coins = Map.copyOf(next);
    }

    public static int count(String id) {
        return coins.getOrDefault(id, 0);
    }

    public static void clear() {
        coins = Map.of();
    }
}
