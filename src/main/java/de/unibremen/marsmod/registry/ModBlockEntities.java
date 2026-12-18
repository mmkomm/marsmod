package de.unibremen.marsmod.registry;

import de.unibremen.marsmod.MarsMod;
import de.unibremen.marsmod.block.entity.BatteryBlockEntity;
import de.unibremen.marsmod.block.entity.BoxBlockEntity;
import de.unibremen.marsmod.block.entity.LampBlockEntity;
import de.unibremen.marsmod.block.entity.SolarPanelBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Block entities of the mod. The signs use the one of vanilla. */
public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MarsMod.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BoxBlockEntity>> BOX = BLOCK_ENTITIES.register("box",
            () -> new BlockEntityType<>(BoxBlockEntity::new, ModBlocks.BOX.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SolarPanelBlockEntity>> SOLAR_PANEL = BLOCK_ENTITIES.register("solar_panel",
            () -> new BlockEntityType<>(SolarPanelBlockEntity::new, ModBlocks.SOLAR_PANEL.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BatteryBlockEntity>> BATTERY = BLOCK_ENTITIES.register("battery",
            () -> new BlockEntityType<>(BatteryBlockEntity::new, ModBlocks.BATTERY.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LampBlockEntity>> LAMP = BLOCK_ENTITIES.register("lamp",
            () -> new BlockEntityType<>(LampBlockEntity::new, ModBlocks.POWERED_LIGHT.get(), ModBlocks.SIGNAL_BEACON.get()));

    public static void addSigns(BlockEntityTypeAddBlocksEvent event) {
        event.modify(BlockEntityTypes.SIGN, ModBlocks.PLASTIC_SIGN.get(), ModBlocks.PLASTIC_WALL_SIGN.get());
    }

    private ModBlockEntities() {
    }
}
