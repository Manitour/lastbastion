package lastbastion.core;

import com.mojang.serialization.Codec;
import java.util.LinkedHashMap;
import java.util.Map;

/** Coins per item id. Immutable: a change makes a new wallet that is stored with setData. */
public record Wallet(Map<String, Integer> coins) {
    public static final Wallet EMPTY = new Wallet(Map.of());
    public static final Codec<Wallet> CODEC = Codec.unboundedMap(Codec.STRING, Codec.INT).xmap(Wallet::new, Wallet::coins);

    public Wallet {
        coins = Map.copyOf(coins);
    }

    public int count(String id) {
        return coins.getOrDefault(id, 0);
    }

    public Wallet with(String id, int count) {
        Map<String, Integer> next = new LinkedHashMap<>(coins);
        if (count <= 0) next.remove(id);
        else next.put(id, count);
        return new Wallet(next);
    }
}
