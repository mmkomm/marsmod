package de.unibremen.marsmod.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import de.unibremen.marsmod.world.density.MarsNoiseChunk;
import de.unibremen.marsmod.world.density.TerrainDensity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Beardifier;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseChunk;

/** Finds the terrain marked with {@link TerrainDensity}, to skip the sky when the chunk is filled. */
@Mixin(NoiseChunk.class)
abstract class NoiseChunkMixin implements MarsNoiseChunk {
    @Shadow
    @Final
    private int cellCountY;
    @Shadow
    @Final
    private DensityFunctions.BeardifierOrMarker beardifier;
    /** The terrain at the corners of the noise cells; null if this world does not mark its terrain. */
    @Unique
    private NoiseChunk.@Nullable NoiseInterpolator marsmod$terrain;

    @Shadow
    protected abstract int cellWidth();

    @Shadow
    protected abstract int cellHeight();

    @Shadow
    protected abstract @Nullable BlockState getInterpolatedState();

    @WrapMethod(method = "wrap")
    private DensityFunction marsmod$findTerrain(DensityFunction function, Operation<DensityFunction> original) {
        if (function instanceof TerrainDensity(DensityFunction terrain)) {
            if (terrain instanceof NoiseChunk.NoiseInterpolator interpolator) {
                marsmod$terrain = interpolator;
            }
            return terrain;                     // the mark itself is not needed any more
        }
        return original.call(function);
    }

    @Override
    public boolean marsmod$canSkipSky() {
        return marsmod$terrain != null && beardifier == Beardifier.EMPTY;
    }

    @Override
    public int marsmod$topCell(int cellZIndex) {
        NoiseInterpolatorAccessor corners = (NoiseInterpolatorAccessor) marsmod$terrain;
        double[] a = corners.marsmod$slice0()[cellZIndex];
        double[] b = corners.marsmod$slice0()[cellZIndex + 1];
        double[] c = corners.marsmod$slice1()[cellZIndex];
        double[] d = corners.marsmod$slice1()[cellZIndex + 1];
        int corner = cellCountY;
        while (corner >= 0 && a[corner] <= 0.0 && b[corner] <= 0.0 && c[corner] <= 0.0 && d[corner] <= 0.0) {
            corner--;
        }
        // the highest corner with terrain is the bottom of the highest cell with terrain
        return Math.min(corner, cellCountY - 1);
    }

    @Override
    public int marsmod$cellWidth() {
        return cellWidth();
    }

    @Override
    public int marsmod$cellHeight() {
        return cellHeight();
    }

    @Override
    public @Nullable BlockState marsmod$interpolatedState() {
        return getInterpolatedState();
    }
}
