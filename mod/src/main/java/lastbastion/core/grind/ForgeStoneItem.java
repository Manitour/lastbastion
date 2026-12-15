package lastbastion.core.grind;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** MF IceStoneItem / FireStoneItem: offhand forging stones, only a tooltip; the table reads the offhand. */
public class ForgeStoneItem extends Item {
    public enum Kind { ICE, FIRE }

    private final Kind kind;

    public ForgeStoneItem(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        String k = kind == Kind.ICE ? "ice_stone" : "fire_stone";
        tooltip.add(Component.translatable("tooltip.lastbastion_core." + k + ".title").withStyle(kind == Kind.ICE ? ChatFormatting.AQUA : ChatFormatting.GOLD, ChatFormatting.BOLD));
        Component desc1 = kind == Kind.ICE
                ? Component.translatable("tooltip.lastbastion_core.ice_stone.desc1", Math.round(lastbastion.core.gear.GearApi.data().grind().session().iceSave() * 100.0))
                : Component.translatable("tooltip.lastbastion_core." + k + ".desc1");
        tooltip.add(desc1.copy().withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.lastbastion_core." + k + ".desc2").withStyle(kind == Kind.ICE ? ChatFormatting.DARK_AQUA : ChatFormatting.GRAY));
    }
}
