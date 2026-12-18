package de.unibremen.marsmod.block.entity;

import de.unibremen.marsmod.energy.EnergyNetworks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** A block that belongs to an energy network: it produces, stores or needs power. */
public abstract class EnergyBlockEntity extends BlockEntity {
    private float supply;

    protected EnergyBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** Power it produces now; 1 is what one device needs. */
    public float production() {
        return 0.0F;
    }

    /** Power it needs now. */
    public float demand() {
        return 0.0F;
    }

    /** Called by the network in every tick. supply: the part of its need that it gets, from 0 to 1. */
    public void setSupply(float supply) {
        this.supply = supply;
    }

    public float supply() {
        return supply;
    }

    /** Changes the look of the block, for example on and off. */
    protected void show(BooleanProperty property, boolean value) {
        if (level != null && getBlockState().getValue(property) != value) {
            level.setBlock(worldPosition, getBlockState().setValue(property, value), Block.UPDATE_ALL);
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel server) {
            EnergyNetworks.add(server, this);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level instanceof ServerLevel server) {
            EnergyNetworks.remove(server, this);
        }
    }
}
