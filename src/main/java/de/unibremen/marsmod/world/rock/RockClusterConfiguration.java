package de.unibremen.marsmod.world.rock;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.valueproviders.FloatProvider;
import net.minecraft.util.valueproviders.FloatProviders;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/**
 * A cluster of rocks on the surface.
 *
 * @param state  the block of the rocks
 * @param rocks  how many rocks lie next to each other
 * @param radius the radius of each rock, in blocks
 */
public record RockClusterConfiguration(BlockState state, IntProvider rocks, FloatProvider radius) implements FeatureConfiguration {
    public static final Codec<RockClusterConfiguration> CODEC = RecordCodecBuilder.create(i -> i.group(
            BlockState.CODEC.fieldOf("state").forGetter(RockClusterConfiguration::state),
            IntProviders.codec(1, 12).fieldOf("rocks").forGetter(RockClusterConfiguration::rocks),
            FloatProviders.codec(0.5F, 5.0F).fieldOf("radius").forGetter(RockClusterConfiguration::radius))
            .apply(i, RockClusterConfiguration::new));
}
