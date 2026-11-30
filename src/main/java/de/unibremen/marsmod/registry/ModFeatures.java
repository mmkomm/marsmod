package de.unibremen.marsmod.registry;

import de.unibremen.marsmod.MarsMod;
import de.unibremen.marsmod.world.rock.RockClusterConfiguration;
import de.unibremen.marsmod.world.rock.RockClusterFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** World generation features of the mod. Where they are placed is in data/marsmod/worldgen. */
public final class ModFeatures {
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, MarsMod.MODID);

    public static final DeferredHolder<Feature<?>, Feature<RockClusterConfiguration>> ROCK_CLUSTER =
            FEATURES.register("rock_cluster", RockClusterFeature::new);

    private ModFeatures() {
    }
}
