package lastbastion.core.grind;

import lastbastion.core.gear.GearApi;
import lastbastion.core.gear.GearData;
import lastbastion.core.gear.WeaponData;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.Mth;

/**
 * MF ForgingQuality as a look: index 0 Rough .. 6 ?? gives colours, badge style and effects. A +N gets its look from
 * grind.json (levels[N].look); +10 is always 6 (MF's max quality).
 */
public final class ForgeLook {
    public static final int ROUGH = 0, FINE = 1, RARE = 2, EPIC = 3, LEGENDARY = 4, MYTHIC = 5, UNKNOWN = 6;
    private static final ChatFormatting[] CHAT = {ChatFormatting.GRAY, ChatFormatting.GREEN, ChatFormatting.AQUA, ChatFormatting.LIGHT_PURPLE,
            ChatFormatting.GOLD, ChatFormatting.RED, ChatFormatting.DARK_RED};
    private static final int[] RGB = {0x9E9E9E, 0x55FF55, 0x55FFFF, 0xFF55FF, 0xFFAA00, 0xFF3333, 0xAA0000};

    private ForgeLook() {}

    /** Look index 0..6 of a +N. */
    public static int of(int level) {
        if (level >= WeaponData.MAX_LEVEL) return UNKNOWN;
        GearData.Level row = GearApi.data().grind().level(level);
        return row == null ? Mth.clamp(level * 6 / 9, 0, 6) : Mth.clamp(row.look(), 0, 6);
    }

    public static ChatFormatting chat(int look) {
        return CHAT[Mth.clamp(look, 0, 6)];
    }

    public static int rgb(int look) {
        return RGB[Mth.clamp(look, 0, 6)];
    }

    /** MF getFormattedBadge with "[+N]" as text. */
    public static MutableComponent badge(int level) {
        int look = of(level);
        MutableComponent c = Component.translatable("lastbastion_core.forge.badge", level);
        return switch (look) {
            case UNKNOWN -> c.withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD);
            case MYTHIC -> c.withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
            case LEGENDARY -> c.withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD);
            default -> c.withStyle(chat(look));
        };
    }

    /** MF createDynamicShimmerText (client clock). */
    public static MutableComponent shimmer(String text, boolean bold) {
        MutableComponent result = Component.empty();
        long time = Util.getMillis();
        int[] palette = {0x8B0000, 0xDC143C, 0xFF2400, 0xFFB300, 0xC51162, 0xAA0000};
        for (int i = 0; i < text.length(); i++) {
            double wave = time / 140.0 - i * 0.45;
            int idx1 = Math.floorMod((int) Math.floor(wave), palette.length);
            int idx2 = (idx1 + 1) % palette.length;
            float frac = (float) (wave - Math.floor(wave));
            Style style = Style.EMPTY.withColor(TextColor.fromRgb(lerpRgb(palette[idx1], palette[idx2], frac))).withBold(bold);
            result.append(Component.literal(String.valueOf(text.charAt(i))).withStyle(style));
        }
        return result;
    }

    private static int lerpRgb(int c1, int c2, float t) {
        t = Mth.clamp(t, 0, 1);
        int r = (int) ((c1 >> 16 & 255) + ((c2 >> 16 & 255) - (c1 >> 16 & 255)) * t);
        int g = (int) ((c1 >> 8 & 255) + ((c2 >> 8 & 255) - (c1 >> 8 & 255)) * t);
        int b = (int) ((c1 & 255) + ((c2 & 255) - (c1 & 255)) * t);
        return r << 16 | g << 8 | b;
    }
}
