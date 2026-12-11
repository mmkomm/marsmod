package de.unibremen.marsmod.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import de.unibremen.marsmod.world.density.MarsNoiseChunk;
import net.minecraft.core.Holder;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;

/**
 * Fills the Mars chunks faster, with the same result.
 * <p>
 * Vanilla works out every block of a chunk from the top of the world down. Mars is 640 blocks high and most of that
 * is sky: on the plains, about 80 % of the work only found air. Here each 4 x 4 column starts at the highest place
 * that can have terrain. The rest is the vanilla method, without the parts that Mars does not have (fluids).
 */
@Mixin(NoiseBasedChunkGenerator.class)
abstract class NoiseBasedChunkGeneratorMixin {
    @Shadow
    @Final
    private Holder<NoiseGeneratorSettings> settings;

    @Shadow
    private NoiseChunk createNoiseChunk(ChunkAccess chunk, StructureManager structureManager, Blender blender, RandomState randomState) {
        throw new AssertionError();
    }

    @Inject(method = "doFill", at = @At("HEAD"), cancellable = true)
    private void marsmod$skipTheSky(Blender blender, StructureManager structureManager, RandomState randomState, ChunkAccess chunk,
            int cellMinY, int cellCountY, CallbackInfoReturnable<ChunkAccess> cir) {
        // vanilla makes the same noise chunk here, and gets this one if it goes on
        NoiseChunk noiseChunk = chunk.getOrCreateNoiseChunk(c -> createNoiseChunk(c, structureManager, blender, randomState));
        if (((MarsNoiseChunk) noiseChunk).marsmod$canSkipSky()) {
            marsmod$fill(chunk, noiseChunk, settings.value().defaultBlock(), cellMinY);
            cir.setReturnValue(chunk);
        }
    }

    @Unique
    private static void marsmod$fill(ChunkAccess chunk, NoiseChunk noiseChunk, BlockState defaultBlock, int cellMinY) {
        MarsNoiseChunk mars = (MarsNoiseChunk) noiseChunk;
        Heightmap oceanFloor = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        Heightmap worldSurface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        ChunkPos chunkPos = chunk.getPos();
        int cellWidth = mars.marsmod$cellWidth();
        int cellHeight = mars.marsmod$cellHeight();
        int cells = 16 / cellWidth;

        noiseChunk.initializeForFirstCellX();
        for (int cellX = 0; cellX < cells; cellX++) {
            noiseChunk.advanceCellX(cellX);
            for (int cellZ = 0; cellZ < cells; cellZ++) {
                for (int cellY = mars.marsmod$topCell(cellZ); cellY >= 0; cellY--) {
                    noiseChunk.selectCellYZ(cellY, cellZ);
                    for (int dy = cellHeight - 1; dy >= 0; dy--) {
                        int y = (cellMinY + cellY) * cellHeight + dy;
                        LevelChunkSection section = chunk.getSection(chunk.getSectionIndex(y));
                        noiseChunk.updateForY(y, (double) dy / cellHeight);
                        for (int dx = 0; dx < cellWidth; dx++) {
                            int x = cellX * cellWidth + dx;
                            noiseChunk.updateForX(chunkPos.getMinBlockX() + x, (double) dx / cellWidth);
                            for (int dz = 0; dz < cellWidth; dz++) {
                                int z = cellZ * cellWidth + dz;
                                noiseChunk.updateForZ(chunkPos.getMinBlockZ() + z, (double) dz / cellWidth);
                                BlockState state = mars.marsmod$interpolatedState();
                                if (state == null) {
                                    state = defaultBlock;
                                }
                                if (!state.isAir()) {
                                    section.setBlockState(x, y & 15, z, state, false);
                                    oceanFloor.update(x, y, z, state);
                                    worldSurface.update(x, y, z, state);
                                }
                            }
                        }
                    }
                }
            }
            noiseChunk.swapSlices();
        }
        noiseChunk.stopInterpolation();
    }
}
