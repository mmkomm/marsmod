package de.unibremen.marsmod.world.density;

import com.mojang.serialization.MapCodec;

import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Marks the terrain part of the final density ({@code marsmod:terrain} in noise_settings/mars.json): the interpolated
 * terrain, before the caves are cut out of it. It does not change the value.
 * <p>
 * Everything else in the final density may only remove blocks, so where the terrain is not above 0, there is air.
 * The filling of the chunks uses this to skip the sky (see {@link MarsNoiseChunk}).
 */
public record TerrainDensity(DensityFunction terrain) implements DensityFunction {
    public static final KeyDispatchDataCodec<TerrainDensity> CODEC = KeyDispatchDataCodec.of(
            DensityFunction.CODEC.fieldOf("argument").xmap(TerrainDensity::new, TerrainDensity::terrain));

    public static MapCodec<TerrainDensity> mapCodec() {
        return CODEC.codec();
    }

    @Override
    public double compute(FunctionContext context) {
        return terrain.compute(context);
    }

    @Override
    public void fillArray(double[] output, ContextProvider contextProvider) {
        terrain.fillArray(output, contextProvider);
    }

    @Override
    public DensityFunction mapChildren(Visitor visitor) {
        return new TerrainDensity(visitor.apply(terrain));
    }

    @Override
    public double minValue() {
        return terrain.minValue();
    }

    @Override
    public double maxValue() {
        return terrain.maxValue();
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
