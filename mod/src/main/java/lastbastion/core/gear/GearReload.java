package lastbastion.core.gear;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;

/**
 * Loads data/lastbastion/forging/{stats,quality,grind}.json into one new GearData snapshot.
 * A missing or broken file keeps the last good part and logs one error line.
 */
final class GearReload extends SimpleJsonResourceReloadListener {
    private static final Logger LOG = LogUtils.getLogger();
    private static final String NS = "lastbastion";

    GearReload() {
        super(new Gson(), "forging");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        GearData d = GearApi.data();
        d = part(files, "stats", GearData.Stats.CODEC, d.stats(), d::withStats,
                s -> s.classes().stream().map(GearData.WeaponClass::problem).filter(p -> p != null).findFirst().orElse(null));
        d = part(files, "quality", GearData.Qualities.CODEC, d.qualities(), d::withQualities, q -> null);
        d = part(files, "grind", GearData.Grind.CODEC, d.grind(), d::withGrind, GearData.Grind::problem);
        GearApi.setData(d);
        LOG.info("[lastbastion_core] forging data: {} weapon classes, {} qualities, {} grind levels",
                d.stats().classes().size(), d.qualities().list().size(), d.grind().levels().size());
    }

    private static <T> GearData part(Map<ResourceLocation, JsonElement> files, String name, Codec<T> codec, T old,
                                     Function<T, GearData> with, Function<T, String> check) {
        JsonElement json = files.get(ResourceLocation.fromNamespaceAndPath(NS, name));
        if (json == null) {
            LOG.error("[lastbastion_core] forging/{}.json missing, keeping the last good copy", name);
            return with.apply(old);
        }
        var result = codec.parse(JsonOps.INSTANCE, json);
        if (result.error().isPresent()) {
            LOG.error("[lastbastion_core] forging/{}.json broken, keeping the last good copy: {}", name, result.error().get().message());
            return with.apply(old);
        }
        T value = result.getOrThrow();
        String problem = check.apply(value);
        if (problem != null) {
            LOG.error("[lastbastion_core] forging/{}.json broken, keeping the last good copy: {}", name, problem);
            return with.apply(old);
        }
        return with.apply(value);
    }
}
