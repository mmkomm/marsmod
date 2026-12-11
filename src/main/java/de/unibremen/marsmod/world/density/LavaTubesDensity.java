package de.unibremen.marsmod.world.density;

import java.util.Objects;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * The lava tubes ({@code marsmod:lava_tubes}): below 0 inside a tube, above 0 elsewhere.
 * <p>
 * A tube is where (sideways / half width)^2 + (up or down / height)^2 + region is below 1:
 * <ul>
 * <li>sideways: {@code side}, 0 on the centre line of a tube;</li>
 * <li>up or down: the distance to {@code centre_y}, the height of the centre line, with a higher roof than floor;</li>
 * <li>{@code region}: 0 where there are tubes, larger elsewhere.</li>
 * </ul>
 * All three depend on x and z only. This is asked for every block of the world, so they are worked out once for each
 * 4 x 4 blocks (interpolated between the corners, like the vanilla terrain) and kept while the blocks above and
 * below them are asked for. Most of the time that shows at once that there is no tube near.
 */
public final class LavaTubesDensity implements DensityFunction {
    private static final MapCodec<LavaTubesDensity> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            DensityFunction.CODEC.fieldOf("side").forGetter(f -> f.side),
            DensityFunction.CODEC.fieldOf("centre_y").forGetter(f -> f.centreY),
            DensityFunction.CODEC.fieldOf("region").forGetter(f -> f.region),
            Codec.doubleRange(1.0E-6, 1.0E6).fieldOf("half_width").forGetter(f -> f.halfWidth),
            Codec.doubleRange(0.1, 64.0).fieldOf("up").forGetter(f -> f.up),
            Codec.doubleRange(0.1, 64.0).fieldOf("down").forGetter(f -> f.down))
            .apply(i, LavaTubesDensity::new));
    public static final KeyDispatchDataCodec<LavaTubesDensity> CODEC = KeyDispatchDataCodec.of(MAP_CODEC);
    private static final double NO_TUBE = 1.0;

    private final DensityFunction side;
    private final DensityFunction centreY;
    private final DensityFunction region;
    private final double halfWidth;
    private final double up;
    private final double down;
    /** The last 4 x 4 blocks. Never changed after it is made, so that several threads can use it. */
    private Columns last;

    public LavaTubesDensity(DensityFunction side, DensityFunction centreY, DensityFunction region, double halfWidth, double up, double down) {
        this.side = side;
        this.centreY = centreY;
        this.region = region;
        this.halfWidth = halfWidth;
        this.up = up;
        this.down = down;
    }

    public static MapCodec<LavaTubesDensity> mapCodec() {
        return MAP_CODEC;
    }

    @Override
    public double compute(FunctionContext context) {
        int x = context.blockX();
        int z = context.blockZ();
        Columns columns = last;
        if (columns == null || columns.quartX != x >> 2 || columns.quartZ != z >> 2) {
            columns = new Columns(x >> 2, z >> 2);
            last = columns;
        }
        int y = context.blockY();
        if (y < columns.lowest || y > columns.highest) {
            return NO_TUBE;
        }
        int i = (x & 3) << 2 | z & 3;
        double below = columns.centreY[i] - y;                  // > 0 below the centre line
        double vertical = Math.max(below / down, -below / up);
        return columns.sideways[i] + vertical * vertical - 1.0;
    }

    /** The tubes in 4 x 4 blocks. */
    private final class Columns {
        private final int quartX;
        private final int quartZ;
        /** Per column: (sideways / half width)^2 + region. */
        private final double[] sideways = new double[16];
        private final double[] centreY = new double[16];
        /** There is no tube in these columns below and above these heights. */
        private final double lowest;
        private final double highest;

        Columns(int quartX, int quartZ) {
            this.quartX = quartX;
            this.quartZ = quartZ;
            double[] sideAt = corners(side);
            double[] centreAt = corners(LavaTubesDensity.this.centreY);
            double regionHere = region.compute(new SinglePointContext(quartX << 2, 0, quartZ << 2));
            double low = Double.POSITIVE_INFINITY;
            double high = Double.NEGATIVE_INFINITY;
            for (int x = 0; x < 4; x++) {
                for (int z = 0; z < 4; z++) {
                    double s = interpolate(sideAt, x, z) / halfWidth;
                    int i = x << 2 | z;
                    sideways[i] = s * s + regionHere;
                    centreY[i] = interpolate(centreAt, x, z);
                    if (sideways[i] < 1.0) {
                        low = Math.min(low, centreY[i] - down);
                        high = Math.max(high, centreY[i] + up);
                    }
                }
            }
            this.lowest = low;
            this.highest = high;
        }

        private double[] corners(DensityFunction function) {
            double[] values = new double[4];
            for (int c = 0; c < 4; c++) {
                values[c] = function.compute(new SinglePointContext(quartX + (c & 1) << 2, 0, quartZ + (c >> 1) << 2));
            }
            return values;
        }

        private static double interpolate(double[] corners, int x, int z) {
            return Mth.lerp2(x / 4.0, z / 4.0, corners[0], corners[1], corners[2], corners[3]);
        }
    }

    @Override
    public void fillArray(double[] output, ContextProvider contextProvider) {
        contextProvider.fillAllDirectly(output, this);
    }

    @Override
    public DensityFunction mapChildren(Visitor visitor) {
        return new LavaTubesDensity(visitor.apply(side), visitor.apply(centreY), visitor.apply(region), halfWidth, up, down);
    }

    @Override
    public double minValue() {
        return -1.0;
    }

    @Override
    public double maxValue() {
        return 1.0E6;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof LavaTubesDensity o && side.equals(o.side) && centreY.equals(o.centreY) && region.equals(o.region)
                && halfWidth == o.halfWidth && up == o.up && down == o.down;
    }

    @Override
    public int hashCode() {
        return Objects.hash(side, centreY, region, halfWidth, up, down);
    }
}
