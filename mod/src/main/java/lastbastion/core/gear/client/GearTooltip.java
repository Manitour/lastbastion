package lastbastion.core.gear.client;

import java.util.ArrayList;
import java.util.List;
import lastbastion.core.gear.GearApi;
import lastbastion.core.gear.GearData;
import lastbastion.core.gear.WeaponData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** "+N" in front of the name, then quality, smith and failstacks under it. Computed from the component, nothing baked. */
final class GearTooltip {
    private GearTooltip() {}

    static void onTooltip(ItemTooltipEvent event) {
        WeaponData d = GearApi.get(event.getItemStack());
        if (d.equals(WeaponData.EMPTY)) return;
        List<Component> tip = event.getToolTip();
        if (tip.isEmpty()) return;
        if (d.level() > 0) {
            ChatFormatting color = d.level() >= WeaponData.MAX_LEVEL ? ChatFormatting.LIGHT_PURPLE : d.level() >= 7 ? ChatFormatting.GOLD : ChatFormatting.YELLOW;
            tip.set(0, Component.empty().append(Component.literal("+" + d.level() + " ").withStyle(color, ChatFormatting.BOLD)).append(tip.get(0)));
        }
        List<Component> extra = new ArrayList<>();
        d.quality().ifPresent(id -> {
            GearData.Quality q = GearApi.data().qualities().get(id).orElse(null);
            Component name = q == null ? Component.literal(id.getPath()) : Component.translatable(q.name()).withStyle(Style.EMPTY.withColor(q.color()));
            extra.add(Component.translatable("lastbastion_core.gear.tooltip.quality", name).withStyle(ChatFormatting.GRAY));
        });
        d.smith().ifPresent(s -> extra.add(Component.translatable("lastbastion_core.gear.tooltip.smith", s).withStyle(ChatFormatting.GRAY)));
        if (d.fails() > 0) extra.add(Component.translatable("lastbastion_core.gear.tooltip.fails", d.fails()).withStyle(ChatFormatting.DARK_GRAY));
        tip.addAll(1, extra);
    }
}
