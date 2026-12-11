package de.unibremen.marsmod.world.biome;

import java.util.stream.Stream;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.MapCodec;

import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;

/**
 * The biomes of Mars ({@code marsmod:mars}): like the vanilla multi-noise biomes, but the same from the bottom to the
 * top of the world, as Mars has no cave biomes. So the biome of a column is looked up once instead of 160 times.
 */
public class MarsBiomeSource extends BiomeSource {
    public static final MapCodec<MarsBiomeSource> CODEC = MultiNoiseBiomeSource.DIRECT_CODEC.xmap(MarsBiomeSource::new, s -> s.biomes);

    private final Climate.ParameterList<Holder<Biome>> biomes;
    /** The last columns, per thread. The biomes only depend on the position and on the seed of the world this belongs to. */
    private final ThreadLocal<Columns> columns = ThreadLocal.withInitial(Columns::new);

    public MarsBiomeSource(Climate.ParameterList<Holder<Biome>> biomes) {
        this.biomes = biomes;
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return biomes.values().stream().map(Pair::getSecond);
    }

    @Override
    public Holder<Biome> getNoiseBiome(int quartX, int quartY, int quartZ, Climate.Sampler sampler) {
        Columns last = columns.get();
        int i = (quartX & 7) << 3 | quartZ & 7;                // 8 x 8 columns: 2 x 2 chunks
        Holder<Biome> biome = last.biome[i];
        if (biome == null || last.x[i] != quartX || last.z[i] != quartZ) {
            Climate.TargetPoint t = sampler.sample(quartX, 0, quartZ);
            biome = biomes.findValue(new Climate.TargetPoint(t.temperature(), t.humidity(), t.continentalness(), t.erosion(), 0L, t.weirdness()));
            last.x[i] = quartX;
            last.z[i] = quartZ;
            last.biome[i] = biome;
        }
        return biome;
    }

    private static final class Columns {
        private final int[] x = new int[64];
        private final int[] z = new int[64];
        @SuppressWarnings("unchecked")
        private final Holder<Biome>[] biome = new Holder[64];
    }
}
