package de.unibremen.marsmod.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Blinks, and is found by the navigation tool, while it has power. */
public class SignalBeaconBlock extends LampBlock {
    public static final MapCodec<SignalBeaconBlock> CODEC = simpleCodec(SignalBeaconBlock::new);

    private static final VoxelShape SHAPE = Block.column(4.0, 0.0, 8.0);

    public SignalBeaconBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<SignalBeaconBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
