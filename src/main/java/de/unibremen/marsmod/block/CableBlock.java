package de.unibremen.marsmod.block;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

import com.mojang.serialization.MapCodec;
import de.unibremen.marsmod.energy.EnergyNetworks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.RedstoneSide;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Lies on the ground and climbs up one block like redstone. It connects to cables, and to devices beside, above and below it. */
public class CableBlock extends Block {
    public static final MapCodec<CableBlock> CODEC = simpleCodec(CableBlock::new);
    public static final Map<Direction, EnumProperty<RedstoneSide>> SIDES = Map.of(
            Direction.NORTH, BlockStateProperties.NORTH_REDSTONE, Direction.EAST, BlockStateProperties.EAST_REDSTONE,
            Direction.SOUTH, BlockStateProperties.SOUTH_REDSTONE, Direction.WEST, BlockStateProperties.WEST_REDSTONE);
    /** There is power in the network: the ends of the cable glow. */
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    private final Function<BlockState, VoxelShape> shapes;

    public CableBlock(BlockBehaviour.Properties properties) {
        super(properties);
        BlockState state = stateDefinition.any().setValue(POWERED, false);
        for (EnumProperty<RedstoneSide> side : SIDES.values()) {
            state = state.setValue(side, RedstoneSide.NONE);
        }
        registerDefaultState(state);
        Map<Direction, VoxelShape> arms = Shapes.rotateHorizontal(Block.box(6.0, 0.0, 0.0, 10.0, 2.0, 6.0));
        Map<Direction, VoxelShape> walls = Shapes.rotateHorizontal(Block.box(6.0, 0.0, 0.0, 10.0, 16.0, 2.0));
        shapes = getShapeForEachState(s -> {
            VoxelShape shape = Block.box(6.0, 0.0, 6.0, 10.0, 2.0, 10.0);
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                RedstoneSide side = s.getValue(SIDES.get(direction));
                if (side.isConnected()) {
                    shape = Shapes.or(shape, arms.get(direction));
                }
                if (side == RedstoneSide.UP) {
                    shape = Shapes.or(shape, walls.get(direction));
                }
            }
            return shape;
        }, POWERED);
    }

    @Override
    protected MapCodec<CableBlock> codec() {
        return CODEC;
    }

    private static boolean isDevice(BlockState state) {
        return state.getBlock() instanceof EnergyBlock;
    }

    private RedstoneSide side(BlockGetter level, BlockPos pos, Direction direction) {
        BlockPos beside = pos.relative(direction);
        BlockState neighbour = level.getBlockState(beside);
        if (isDevice(neighbour) || neighbour.is(this)) {
            return RedstoneSide.SIDE;
        }
        if (isOpen(level, pos.above()) && level.getBlockState(beside.above()).is(this)) {
            return RedstoneSide.UP;
        }
        return isOpen(level, beside) && level.getBlockState(beside.below()).is(this) ? RedstoneSide.SIDE : RedstoneSide.NONE;
    }

    /** A cable can pass the edge of a block here. */
    private static boolean isOpen(BlockGetter level, BlockPos pos) {
        return !level.getBlockState(pos).isRedstoneConductor(level, pos);
    }

    private BlockState connect(BlockGetter level, BlockPos pos, BlockState state) {
        for (Map.Entry<Direction, EnumProperty<RedstoneSide>> side : SIDES.entrySet()) {
            state = state.setValue(side.getValue(), side(level, pos, side.getKey()));
        }
        return state;
    }

    /** Adds the places that the cable at pos is connected to. */
    public static void collectConnections(Level level, BlockPos pos, BlockState state, List<BlockPos> connections) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            RedstoneSide side = state.getValue(SIDES.get(direction));
            BlockPos beside = pos.relative(direction);
            if (side == RedstoneSide.UP) {
                connections.add(beside.above());
            } else if (side == RedstoneSide.SIDE) {
                BlockState neighbour = level.isLoaded(beside) ? level.getBlockState(beside) : state;
                connections.add(isDevice(neighbour) || neighbour.getBlock() instanceof CableBlock ? beside : beside.below());
            }
        }
        for (Direction direction : Direction.Plane.VERTICAL) {
            if (isDevice(level.getBlockState(pos.relative(direction)))) {
                connections.add(pos.relative(direction));
            }
        }
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return connect(context.getLevel(), context.getClickedPos(), defaultBlockState());
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return below.isFaceSturdy(level, pos.below(), Direction.UP) || isDevice(below);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction,
            BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
        if (direction == Direction.DOWN && !canSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return connect(level, pos, state);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        boolean isNew = !oldState.is(this);
        if (level instanceof ServerLevel server && (isNew || oldState.setValue(POWERED, false) != state.setValue(POWERED, false))) {
            EnergyNetworks.changed(server, pos);
            if (isNew) {
                updateDiagonal(server, pos);
            }
        }
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        EnergyNetworks.changed(level, pos);
        updateDiagonal(level, pos);
    }

    /** Cables one block higher or lower are not told about changes by the game. */
    private void updateDiagonal(ServerLevel level, BlockPos pos) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            for (int dy = -1; dy <= 1; dy += 2) {
                BlockPos other = pos.relative(direction).above(dy);
                BlockState state = level.getBlockState(other);
                if (state.is(this)) {
                    level.setBlock(other, connect(level, other, state), Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        EnergyBlock.tellPower(level, pos, player);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.apply(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.NORTH_REDSTONE, BlockStateProperties.EAST_REDSTONE, BlockStateProperties.SOUTH_REDSTONE, BlockStateProperties.WEST_REDSTONE, POWERED);
    }
}
