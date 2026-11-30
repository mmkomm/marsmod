package de.unibremen.marsmod.world.rock;

import org.jspecify.annotations.Nullable;

import de.unibremen.marsmod.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;

/**
 * Rocks lying on the regolith: a few lumps next to each other, each one wider than high, partly sunk into
 * the ground and with a rough outline. Only air and the blocks of the Mars terrain are replaced, and a
 * block is put in the air only on top of another one, so that no part of a rock hangs over a hole.
 */
public class RockClusterFeature extends Feature<RockClusterConfiguration> {
    /** Features may change blocks up to 16 blocks around their chunk; the cluster stays well inside that. */
    private static final int MAX_SPREAD = 10;
    /** The next rock of a cluster may lie at most this many blocks higher than where the search starts. */
    private static final int MAX_CLIMB = 4;

    public RockClusterFeature() {
        super(RockClusterConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<RockClusterConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        RockClusterConfiguration config = context.config();
        BlockPos origin = groundAt(level, context.origin().getX(), context.origin().getY(), context.origin().getZ());
        if (origin == null) {
            return false;
        }
        int rocks = config.rocks().sample(random);
        double x = origin.getX() + 0.5;
        double z = origin.getZ() + 0.5;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean placed = false;
        for (int n = 0; n < rocks; n++) {
            BlockPos ground = groundAt(level, Mth.floor(x), origin.getY() + 4, Mth.floor(z));
            if (ground == null) {
                break;
            }
            float radius = config.radius().sample(random);
            double height = radius * (0.75 + 0.25 * random.nextDouble());   // nearly as high as wide
            double centreY = ground.getY() - radius * 0.15;           // a little sunk into the ground
            int reach = Mth.ceil(radius);
            for (int dx = -reach; dx <= reach; dx++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    for (int dy = -reach; dy <= reach; dy++) {   // from the bottom up, so that each block rests on the one below
                        double bx = Mth.floor(x) + dx + 0.5 - x;
                        double bz = Mth.floor(z) + dz + 0.5 - z;
                        double by = Mth.floor(centreY) + dy + 0.5 - centreY;
                        double d = (bx * bx + bz * bz) / (radius * radius) + by * by / (height * height);
                        if (d > 1.0 - 0.15 * random.nextDouble()) {   // slightly rough outline
                            continue;
                        }
                        pos.set(Mth.floor(x) + dx, Mth.floor(centreY) + dy, Mth.floor(z) + dz);
                        BlockState old = level.getBlockState(pos);
                        // in the air only on top of something: no overhangs over holes, no loose blocks
                        boolean supported = !old.isAir() || !level.isEmptyBlock(pos.below());
                        if (supported && (old.isAir() || old.is(ModTags.MARS_TERRAIN))) {
                            level.setBlock(pos, config.state(), 2);
                            placed = true;
                        }
                    }
                }
            }
            // the next rock lies next to this one
            double angle = random.nextDouble() * Math.PI * 2.0;
            double step = radius * (0.8 + 0.7 * random.nextDouble());
            x = Mth.clamp(x + Math.cos(angle) * step, origin.getX() - MAX_SPREAD, origin.getX() + MAX_SPREAD);
            z = Mth.clamp(z + Math.sin(angle) * step, origin.getZ() - MAX_SPREAD, origin.getZ() + MAX_SPREAD);
        }
        return placed;
    }

    /**
     * The first air block above the ground, searching down from y. Null if the ground is more than
     * MAX_CLIMB blocks higher (a wall: rocks would cover the hole next to it) or there is no ground.
     */
    private static @Nullable BlockPos groundAt(WorldGenLevel level, int x, int y, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, y, z);
        for (int climb = 0; !level.isEmptyBlock(pos); climb++) {
            if (climb == MAX_CLIMB || pos.getY() >= level.getMaxY()) {
                return null;
            }
            pos.move(0, 1, 0);
        }
        while (pos.getY() > level.getMinY() + 4 && level.isEmptyBlock(pos.below())) {
            pos.move(0, -1, 0);
        }
        return pos.getY() > level.getMinY() + 4 ? pos.immutable() : null;
    }
}
