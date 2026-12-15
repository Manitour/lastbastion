package lastbastion.core.gear;

import java.util.HashSet;
import java.util.Set;
import com.mojang.logging.LogUtils;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import org.slf4j.Logger;

/**
 * The +N and quality stats, computed at read time from the component and GearData (nothing is baked into the stack).
 * NeoForge's ItemAttributeModifierEvent is the root event: Apothic Attributes fires its own StackAttributeModifiersEvent
 * from inside a listener of it and keeps the modifiers already in the event, so one listener here covers both
 * (checked on the AI server with Apotheosis 8.9.0 and Apothic Attributes 2.11.0, see FORGE-grind-A-progress.md).
 */
final class GearAttributes {
    private static final Logger LOG = LogUtils.getLogger();
    private static final Set<ResourceLocation> WARNED = new HashSet<>();

    private GearAttributes() {}

    static void onModifiers(ItemAttributeModifierEvent event) {
        ItemStack s = event.getItemStack();
        WeaponData d = s.get(GearInit.WEAPON.get());
        if (d == null || (d.level() == 0 && d.quality().isEmpty())) return;
        GearData.WeaponClass c = GearApi.weaponClass(s);
        if (c == null) return;
        Holder<Attribute> attr = attribute(c.attribute());
        if (attr == null) return;
        if (d.level() > 0) {
            double pct = c.percentAt(d.level());
            if (pct != 0) event.addModifier(attr, new AttributeModifier(GearApi.id("grind_" + d.level()), pct / 100.0, c.operation()), EquipmentSlotGroup.MAINHAND);
        }
        d.quality().flatMap(q -> GearApi.data().qualities().get(q)).ifPresent(q -> {
            if (q.bonus() != 0) event.addModifier(attr, new AttributeModifier(GearApi.id("quality_" + q.id().getPath()), q.bonus() / 100.0, c.operation()), EquipmentSlotGroup.MAINHAND);
        });
    }

    static Holder<Attribute> attribute(ResourceLocation id) {
        var h = BuiltInRegistries.ATTRIBUTE.getHolder(id);
        if (h.isPresent()) return h.get();
        synchronized (WARNED) {
            if (WARNED.add(id)) LOG.error("[lastbastion_core] forging/stats.json: unknown attribute {}", id);
        }
        return null;
    }
}
