package de.unibremen.marsmod;

import com.mojang.logging.LogUtils;
import de.unibremen.marsmod.config.MarsConfig;
import de.unibremen.marsmod.registry.ModBlockEntities;
import de.unibremen.marsmod.registry.ModBlocks;
import de.unibremen.marsmod.registry.ModCreativeTabs;
import de.unibremen.marsmod.registry.ModDataComponents;
import de.unibremen.marsmod.registry.ModFeatures;
import de.unibremen.marsmod.registry.ModItems;
import de.unibremen.marsmod.registry.ModMenus;
import de.unibremen.marsmod.registry.ModSounds;
import de.unibremen.marsmod.registry.ModStructures;
import de.unibremen.marsmod.registry.ModWorldgen;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;

@Mod(MarsMod.MODID)
public class MarsMod {
    public static final String MODID = "marsmod";
    public static final Logger LOGGER = LogUtils.getLogger();

    public MarsMod(IEventBus modEventBus, ModContainer modContainer) {
        ModSounds.SOUNDS.register(modEventBus);
        ModBlocks.BLOCKS.register(modEventBus);
        ModDataComponents.COMPONENTS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        modEventBus.addListener(ModBlockEntities::addSigns);
        ModMenus.MENUS.register(modEventBus);
        ModCreativeTabs.TABS.register(modEventBus);
        ModStructures.TYPES.register(modEventBus);
        ModStructures.PIECES.register(modEventBus);
        ModFeatures.FEATURES.register(modEventBus);
        ModWorldgen.DENSITY_FUNCTIONS.register(modEventBus);
        ModWorldgen.BIOME_SOURCES.register(modEventBus);
        modContainer.registerConfig(ModConfig.Type.COMMON, MarsConfig.SPEC);
    }
}
