package de.unibremen.marsmod.world.density;

import org.jspecify.annotations.Nullable;

import net.minecraft.world.level.block.state.BlockState;

/** Added to the vanilla NoiseChunk by a mixin: what the filling of the Mars chunks needs from it. */
public interface MarsNoiseChunk {
    /** Whether the sky can be skipped: the noise settings mark their terrain (TerrainDensity) and no structure adds to it. */
    boolean marsmod$canSkipSky();

    /**
     * The highest noise cell of the column that can contain blocks, or -1 if there is none: all the cells above have no
     * terrain at any of their eight corners, and the values in between are interpolated, so they are only air.
     */
    int marsmod$topCell(int cellZIndex);

    int marsmod$cellWidth();

    int marsmod$cellHeight();

    /** The block at the current position; null for the default block. */
    @Nullable BlockState marsmod$interpolatedState();
}
