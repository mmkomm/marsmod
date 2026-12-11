package de.unibremen.marsmod.world.crater;

import de.unibremen.marsmod.registry.ModBlocks;
import de.unibremen.marsmod.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

/**
 * Shapes the terrain of a giant crater, one chunk at a time.
 * <p>
 * Profile, with r = distance from the centre / local radius:
 * <ul>
 * <li>r &lt; 0.35: the floor, {@code depth} below the original centre height, with a central peak in large craters;</li>
 * <li>0.35 to 1: the inner wall rises smoothly to the rim, which is {@code rim} above the centre height;</li>
 * <li>1 to 1.6: the outer slope falls smoothly from the rim to the surrounding terrain.</li>
 * </ul>
 * The walls are long enough that no slope is steeper than about 45 degrees: the
 * steepest part of the inner wall rises (depth + rim) * 1.5 over 0.65 radii, about 0.7 blocks per block. The rim
 * height is the crater's own (from the centre), not the local terrain's, so a higher side does not make the wall
 * steeper. The slopes are covered with loose regolith; rock shows in patches on about a fifth of the inner wall.
 * <p>
 * So that no two craters look alike and none is a perfect circle, the radius and the rim height change
 * with the direction (a few random waves around the crater), and a small noise roughens the surface.
 * All of it is derived from the centre position, so every chunk of the crater computes the same shape.
 */
public class GiantCraterPiece extends StructurePiece {
    /** Depth of the floor below the original centre height, as a fraction of the radius. */
    private static final double DEPTH_RATIO = 0.2;
    /** Height of the rim above the original centre height, as a fraction of the radius. */
    private static final double RIM_RATIO = 0.06;
    /** The inner wall: from the edge of the floor to the rim. */
    private static final double FLOOR_EDGE = 0.35;
    /** Craters with at least this radius get a central peak, PEAK_RATIO of the depth high and PEAK_SIZE radii wide. */
    private static final int CENTRAL_PEAK_RADIUS = 95;
    private static final double PEAK_RATIO = 0.35;
    private static final double PEAK_SIZE = 0.25;
    /** How far the outline can bulge in or out, as a fraction of the radius. */
    private static final double OUTLINE_VARIATION = 0.18;
    /** Blocks of roughness on the surface of the crater, and the scale of the bumps (smaller: wider bumps). */
    private static final double ROUGHNESS = 1.5;
    private static final double ROUGHNESS_SCALE = 0.04;
    /** Rock patches on the inner wall, between ROCK_FROM and ROCK_TO radii: where a noise is above ROCK_PATCHES (higher: less rock). */
    private static final double ROCK_PATCHES = 0.45;
    private static final double ROCK_PATCH_SCALE = 0.07;
    private static final double ROCK_FROM = 0.5;
    private static final double ROCK_TO = 1.05;
    /** Layers of loose regolith over the rock on the slopes. */
    private static final int REGOLITH_LAYERS = 3;
    /** Beyond this, the slope keeps the block of the biome around, so that the crater does not stand out as a ring. */
    private static final double OWN_SURFACE_EDGE = 1.1;
    private static final double OUTER_EDGE = 1.6;
    private static final double MAX_OUTLINE = 1.0 + OUTLINE_VARIATION;

    private final int centerX;
    private final int centerY;
    private final int centerZ;
    private final int radius;

    public GiantCraterPiece(int centerX, int centerY, int centerZ, int radius, LevelHeightAccessor height) {
        super(ModStructures.GIANT_CRATER_PIECE.get(), 0, box(centerX, centerZ, radius, height.getMinY(), height.getMaxY()));
        this.centerX = centerX;
        this.centerY = centerY;
        this.centerZ = centerZ;
        this.radius = radius;
    }

    public GiantCraterPiece(CompoundTag tag) {
        super(ModStructures.GIANT_CRATER_PIECE.get(), tag);
        this.centerX = tag.getIntOr("CX", 0);
        this.centerY = tag.getIntOr("CY", 64);
        this.centerZ = tag.getIntOr("CZ", 0);
        this.radius = tag.getIntOr("R", 64);
    }

    private static BoundingBox box(int x, int z, int radius, int minY, int maxY) {
        int reach = (int) Math.ceil(radius * OUTER_EDGE * MAX_OUTLINE);
        return new BoundingBox(x - reach, minY, z - reach, x + reach, maxY, z + reach);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt("CX", centerX);
        tag.putInt("CY", centerY);
        tag.putInt("CZ", centerZ);
        tag.putInt("R", radius);
    }

    /** Waves around the crater: sum of a few sines of the angle, with random amplitudes and phases. */
    private static final class Waves {
        private final double[] amplitude = new double[4];
        private final double[] phase = new double[4];

        /** 1 + 1/2 + 1/3 + 1/4: keeps the sum of all waves within +-strength. */
        private static final double HARMONIC_SUM = 25.0 / 12.0;

        Waves(RandomSource random, double strength) {
            for (int k = 0; k < amplitude.length; k++) {
                amplitude[k] = strength * random.nextDouble() / (k + 1) / HARMONIC_SUM;
                phase[k] = random.nextDouble() * Math.PI * 2.0;
            }
        }

        /** Roughly between -strength and +strength. */
        double at(double angle) {
            double sum = 0.0;
            for (int k = 0; k < amplitude.length; k++) {
                sum += amplitude[k] * Math.sin((k + 2) * angle + phase[k]);
            }
            return sum;
        }
    }

    /** 0 at a, 1 at b, smooth at both ends; its steepest slope is 1.5 / (b - a). */
    private static double smoothstep(double a, double b, double x) {
        double t = Math.clamp((x - a) / (b - a), 0.0, 1.0);
        return t * t * (3.0 - 2.0 * t);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator, RandomSource random,
            BoundingBox chunkBB, ChunkPos chunkPos, BlockPos referencePos) {
        RandomSource shape = RandomSource.create(centerX * 341873128712L + centerZ * 132897987541L);
        Waves outline = new Waves(shape, OUTLINE_VARIATION);
        Waves rimWaves = new Waves(shape, 0.6);
        SimplexNoise rough = new SimplexNoise(shape);
        SimplexNoise rockPatches = new SimplexNoise(shape);

        double floorY = centerY - radius * DEPTH_RATIO;
        double peak = radius >= CENTRAL_PEAK_RADIUS ? radius * DEPTH_RATIO * PEAK_RATIO : 0.0;
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState regolith = ModBlocks.REGOLITH_LOOSE.get().defaultBlockState();
        BlockState rock = ModBlocks.ROCK.get().defaultBlockState();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int minY = level.getMinY() + 1;
        int maxY = level.getMaxY();

        for (int x = Math.max(chunkBB.minX(), boundingBox.minX()); x <= Math.min(chunkBB.maxX(), boundingBox.maxX()); x++) {
            for (int z = Math.max(chunkBB.minZ(), boundingBox.minZ()); z <= Math.min(chunkBB.maxZ(), boundingBox.maxZ()); z++) {
                double dx = x - centerX;
                double dz = z - centerZ;
                double angle = Math.atan2(dz, dx);
                double localRadius = radius * (1.0 + outline.at(angle));
                double r = Math.sqrt(dx * dx + dz * dz) / localRadius;
                if (r >= OUTER_EDGE) {
                    continue;
                }
                double rimY = centerY + radius * RIM_RATIO * (1.0 + rimWaves.at(angle));
                int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
                double target;
                if (r < 1.0) {
                    target = floorY + (rimY - floorY) * smoothstep(FLOOR_EDGE, 1.0, r) + peak * (1.0 - smoothstep(0.0, PEAK_SIZE, r));
                } else {
                    target = rimY + (surface - rimY) * smoothstep(1.0, OUTER_EDGE, r);
                }
                // bumps, fading out towards the outer edge so that the crater meets the terrain smoothly
                target += ROUGHNESS * rough.getValue(x * ROUGHNESS_SCALE, z * ROUGHNESS_SCALE) * (1.0 - smoothstep(1.0, OUTER_EDGE, r));
                // rock patches on the inner wall stand out of the regolith by a block, like rock showing through the sand
                boolean rockPatch = r > ROCK_FROM && r < ROCK_TO
                        && rockPatches.getValue(x * ROCK_PATCH_SCALE, z * ROCK_PATCH_SCALE) > ROCK_PATCHES;
                if (rockPatch) {
                    target += 1.0;
                }
                int top = Math.clamp(Math.round((float) target), minY, maxY - 1);
                if (top == surface) {
                    continue;
                }
                // the surface block: loose regolith inside, the biome's own block on the outer slope
                BlockState outside = level.getBlockState(pos.set(x, surface, z));
                BlockState cover = rockPatch ? rock : r < OWN_SURFACE_EDGE || outside.isAir() ? regolith : outside;
                if (top < surface) {
                    for (int y = surface; y > top; y--) {
                        level.setBlock(pos.set(x, y, z), air, 2);
                    }
                } else {
                    for (int y = surface + 1; y <= top; y++) {
                        level.setBlock(pos.set(x, y, z), rock, 2);
                    }
                }
                for (int y = top; y > top - REGOLITH_LAYERS; y--) {
                    level.setBlock(pos.set(x, y, z), cover == regolith || y == top ? cover : rock, 2);
                }
            }
        }
    }
}
