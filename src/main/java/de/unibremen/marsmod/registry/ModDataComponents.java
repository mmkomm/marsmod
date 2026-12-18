package de.unibremen.marsmod.registry;

import com.mojang.serialization.Codec;
import de.unibremen.marsmod.MarsMod;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Data of the mod that is stored in items. */
public final class ModDataComponents {
    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MarsMod.MODID);

    /** Charge of a battery, from 0 to 1. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Float>> CHARGE = COMPONENTS.registerComponentType("charge",
            builder -> builder.persistent(Codec.floatRange(0.0F, 1.0F)).networkSynchronized(ByteBufCodecs.FLOAT));

    private ModDataComponents() {
    }
}
