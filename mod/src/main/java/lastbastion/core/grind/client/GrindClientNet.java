package lastbastion.core.grind.client;

import com.mojang.logging.LogUtils;
import java.lang.reflect.Constructor;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;

/**
 * Sends the three C2S grind payloads of slices/FORGE-grind.md ({@code GrindStartPayload()},
 * {@code GrindStrikePayload(int elapsedMs)}, {@code GrindDoublePayload(boolean accept)}).
 * The records belong to the grind server package; they are found by name (top level in {@code lastbastion.core.grind}
 * or nested in {@code GrindNet}) so the client compiles on its own. Each method returns false when the class is missing.
 */
final class GrindClientNet {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String[] PREFIXES = {"lastbastion.core.grind.", "lastbastion.core.grind.GrindNet$", "lastbastion.core.grind.net."};
    private static final Map<String, Constructor<?>> FOUND = new HashMap<>();

    private GrindClientNet() {}

    static boolean start() {
        return send("GrindStartPayload");
    }

    static boolean strike(int elapsedMs) {
        return send("GrindStrikePayload", elapsedMs);
    }

    static boolean dbl(boolean accept) {
        return send("GrindDoublePayload", accept);
    }

    private static boolean send(String name, Object... args) {
        try {
            Constructor<?> c = FOUND.get(name);
            if (c == null) {
                c = find(name, args.length);
                if (c == null) {
                    LOGGER.warn("[lastbastion_core] grind payload {} not found: grind server part missing", name);
                    return false;
                }
                FOUND.put(name, c);
            }
            PacketDistributor.sendToServer((CustomPacketPayload) c.newInstance(args));
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.warn("[lastbastion_core] grind payload {} could not be sent: {}", name, e.toString());
            return false;
        }
    }

    private static Constructor<?> find(String name, int params) {
        ClassLoader loader = GrindClientNet.class.getClassLoader();
        for (String prefix : PREFIXES) {
            try {
                Class<?> cls = Class.forName(prefix + name, false, loader);
                if (!CustomPacketPayload.class.isAssignableFrom(cls)) continue;
                for (Constructor<?> c : cls.getDeclaredConstructors()) {
                    if (c.getParameterCount() == params) {
                        c.setAccessible(true);
                        return c;
                    }
                }
            } catch (ClassNotFoundException ignored) {
                // try the next place
            }
        }
        return null;
    }
}
