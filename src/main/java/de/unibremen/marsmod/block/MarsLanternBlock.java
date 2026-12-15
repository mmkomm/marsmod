package de.unibremen.marsmod.block;

import java.util.Map;
import java.util.function.Function;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The torch of Mars: a small electric lamp on the floor, under the ceiling, or straight on a wall. */
public class MarsLanternBlock extends FaceAttachedHorizontalDirectionalBlock {
    public static final MapCodec<MarsLanternBlock> CODEC = simpleCodec(MarsLanternBlock::new);

    private final Function<BlockState, VoxelShape> shapes;

    public MarsLanternBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(FACE, AttachFace.WALL));
        Map<Direction, VoxelShape> floor = Shapes.rotateHorizontal(Block.box(6.5, 0.0, 7.0, 9.5, 4.0, 9.0));
        Map<Direction, VoxelShape> ceiling = Shapes.rotateHorizontal(Block.box(6.5, 12.0, 7.0, 9.5, 16.0, 9.0));
        Map<Direction, VoxelShape> wall = Shapes.rotateHorizontal(Block.box(6.5, 6.0, 14.0, 9.5, 10.0, 16.0));
        shapes = getShapeForEachState(state -> (switch (state.getValue(FACE)) {
            case FLOOR -> floor;
            case CEILING -> ceiling;
            case WALL -> wall;
        }).get(state.getValue(FACING)));
    }

    @Override
    protected MapCodec<MarsLanternBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.apply(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, FACE);
    }
}
