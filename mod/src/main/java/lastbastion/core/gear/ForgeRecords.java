package lastbastion.core.gear;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

/** Leaderboard of +10 weapons: SavedData "lastbastion_forge" on the overworld. */
public final class ForgeRecords extends SavedData {
    public static final String NAME = "lastbastion_forge";

    /** One weapon reaching +10. */
    public record Entry(UUID player, String name, String item, String itemId, long time) {}

    private final List<Entry> entries = new ArrayList<>();

    public static ForgeRecords get(MinecraftServer srv) {
        return srv.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(ForgeRecords::new, ForgeRecords::load, null), NAME);
    }

    private static ForgeRecords load(CompoundTag tag, HolderLookup.Provider provider) {
        ForgeRecords r = new ForgeRecords();
        ListTag list = tag.getList("max", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag e = list.getCompound(i);
            if (!e.hasUUID("player")) continue;
            r.entries.add(new Entry(e.getUUID("player"), e.getString("name"), e.getString("item"), e.getString("item_id"), e.getLong("time")));
        }
        return r;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        for (Entry e : entries) {
            CompoundTag t = new CompoundTag();
            t.putUUID("player", e.player());
            t.putString("name", e.name());
            t.putString("item", e.item());
            t.putString("item_id", e.itemId());
            t.putLong("time", e.time());
            list.add(t);
        }
        tag.put("max", list);
        return tag;
    }

    void add(ServerPlayer p, ItemStack s) {
        entries.add(new Entry(p.getUUID(), p.getGameProfile().getName(), s.getHoverName().getString(),
                BuiltInRegistries.ITEM.getKey(s.getItem()).toString(), System.currentTimeMillis()));
        setDirty();
    }

    public List<Entry> entries() {
        return Collections.unmodifiableList(entries);
    }
}
