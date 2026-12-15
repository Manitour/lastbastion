package lastbastion.core.grind;

import java.util.Locale;
import lastbastion.core.gear.GearApi;
import lastbastion.core.gear.GearData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Master Forging HammerTier: order, colour and mastered flag; the numbers come from grind.json "hammers" (same order). */
public enum HammerTier {
    IRON(false, ChatFormatting.WHITE),
    MASTERED_IRON(true, ChatFormatting.AQUA),
    DIAMOND(false, ChatFormatting.AQUA),
    MASTERED_DIAMOND(true, ChatFormatting.LIGHT_PURPLE),
    NETHERITE(false, ChatFormatting.GOLD),
    MASTERED_NETHERITE(true, ChatFormatting.RED);

    private final boolean mastered;
    private final ChatFormatting color;

    HammerTier(boolean mastered, ChatFormatting color) {
        this.mastered = mastered;
        this.color = color;
    }

    /** MF getLevel(): 0..5, also the start bonus of the bar. */
    public int level() {
        return ordinal();
    }

    public boolean mastered() {
        return mastered;
    }

    public ChatFormatting color() {
        return color;
    }

    public GearData.Hammer data() {
        return GearApi.data().grind().hammer(ordinal());
    }

    public MutableComponent title() {
        return Component.translatable("item.lastbastion_core." + name().toLowerCase(Locale.ROOT) + "_forging_hammer");
    }

    public static HammerTier byOrdinal(int i) {
        HammerTier[] v = values();
        return v[Math.max(0, Math.min(v.length - 1, i))];
    }
}
