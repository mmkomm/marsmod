package de.unibremen.marsmod.registry;

import com.mojang.serialization.MapCodec;

import de.unibremen.marsmod.MarsMod;
import de.unibremen.marsmod.world.biome.MarsBiomeSource;
import de.unibremen.marsmod.world.density.LavaTubesDensity;
import de.unibremen.marsmod.world.density.TerrainDensity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The mod's own building blocks for the world generation files in data/marsmod. */
public final class ModWorldgen {
    public static final DeferredRegister<MapCodec<? extends DensityFunction>> DENSITY_FUNCTIONS =
            DeferredRegister.create(Registries.DENSITY_FUNCTION_TYPE, MarsMod.MODID);
    public static final DeferredRegister<MapCodec<? extends BiomeSource>> BIOME_SOURCES =
            DeferredRegister.create(Registries.BIOME_SOURCE, MarsMod.MODID);

    static {
        DENSITY_FUNCTIONS.register("terrain", TerrainDensity::mapCodec);
        DENSITY_FUNCTIONS.register("lava_tubes", LavaTubesDensity::mapCodec);
        BIOME_SOURCES.register("mars", () -> MarsBiomeSource.CODEC);
    }

    private ModWorldgen() {
    }
}
