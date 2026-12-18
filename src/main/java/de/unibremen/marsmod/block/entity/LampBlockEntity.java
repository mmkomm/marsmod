package de.unibremen.marsmod.block.entity;

import de.unibremen.marsmod.block.EnergyBlock;
import de.unibremen.marsmod.energy.SignalBeacons;
import de.unibremen.marsmod.registry.ModBlockEntities;
import de.unibremen.marsmod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** The powered light and the signal beacon: on while they get at least half of the power they need. */
public class LampBlockEntity extends EnergyBlockEntity {
    public LampBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LAMP.get(), pos, state);
    }

    @Override
    public float demand() {
        return 1.0F;
    }

    @Override
    public void setSupply(float supply) {
        super.setSupply(supply);
        boolean on = supply >= 0.5F;
        if (on != getBlockState().getValue(EnergyBlock.ACTIVE)) {
            show(EnergyBlock.ACTIVE, on);
            if (level instanceof ServerLevel server && getBlockState().is(ModBlocks.SIGNAL_BEACON)) {
                SignalBeacons.of(server).set(worldPosition, on);
            }
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level instanceof ServerLevel server && state.is(ModBlocks.SIGNAL_BEACON)) {
            SignalBeacons.of(server).set(pos, false);
        }
    }
}
