package de.unibremen.marsmod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.world.level.levelgen.NoiseChunk;

/** The values at the corners of the noise cells, on the two sides of the cells being filled: [cell z][cell y]. */
@Mixin(NoiseChunk.NoiseInterpolator.class)
public interface NoiseInterpolatorAccessor {
    @Accessor("slice0")
    double[][] marsmod$slice0();

    @Accessor("slice1")
    double[][] marsmod$slice1();
}
