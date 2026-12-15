package lastbastion.core.gear;

import lastbastion.core.LastBastionCore;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Gear package: the weapon component, balancing data, +N stats, tooltip data, /lbgear. */
public final class GearInit {
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, LastBastionCore.MODID);

    /** {@code lastbastion_core:weapon}: never rename. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<WeaponData>> WEAPON = COMPONENTS.registerComponentType("weapon",
            b -> b.persistent(WeaponData.CODEC).networkSynchronized(WeaponData.STREAM_CODEC));

    private GearInit() {}

    public static void register(IEventBus modBus) {
        COMPONENTS.register(modBus);
    }
}
