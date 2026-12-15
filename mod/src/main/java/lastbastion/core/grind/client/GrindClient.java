package lastbastion.core.grind.client;

import lastbastion.core.LastBastionCore;
import lastbastion.core.grind.GrindInit;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** Grind client: the Forge Table renderer, the HUD above the hotbar and MF's totem animation on finalize. */
public final class GrindClient {
    private GrindClient() {}

    public static void register(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) -> e.registerBlockEntityRenderer(GrindInit.TABLE_BE.get(), ForgeTableRenderer::new));
        modBus.addListener((RegisterGuiLayersEvent e) -> e.registerAbove(VanillaGuiLayers.HOTBAR,
                ResourceLocation.fromNamespaceAndPath(LastBastionCore.MODID, "forging_hud"), new ForgeHud()));
    }

    /** MF ClientAnimationHelper.displayTotemActivation (only called on the client side of the block entity tick). */
    public static void totem(ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gameRenderer != null) mc.gameRenderer.displayItemActivation(stack);
    }
}
