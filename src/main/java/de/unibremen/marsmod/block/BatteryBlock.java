package de.unibremen.marsmod.block;

import com.mojang.serialization.MapCodec;
import de.unibremen.marsmod.block.entity.BatteryBlockEntity;
import de.unibremen.marsmod.registry.ModSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Charges from the power that is left over and gives it back when there is too little. */
public class BatteryBlock extends EnergyBlock {
    public static final MapCodec<BatteryBlock> CODEC = simpleCodec(BatteryBlock::new);
    /** 0 %, 25 %, 50 %, 75 % and 100 %. */
    public static final IntegerProperty CHARGE = IntegerProperty.create("charge", 0, 4);

    public BatteryBlock(BlockBehaviour.Properties properties) {
        super(BatteryBlockEntity::new, properties);
        registerDefaultState(defaultBlockState().setValue(CHARGE, 0));
    }

    @Override
    protected MapCodec<BatteryBlock> codec() {
        return CODEC;
    }

    @Override
    protected SoundEvent activeSound() {
        return ModSounds.POWER_LOOP;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(CHARGE);
    }
}
