package de.unibremen.marsmod.energy;

import java.util.ArrayList;
import java.util.List;

import de.unibremen.marsmod.block.CableBlock;
import de.unibremen.marsmod.block.entity.BatteryBlockEntity;
import de.unibremen.marsmod.block.entity.EnergyBlockEntity;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Devices and batteries connected by cables. The unit of power is what one device needs.
 * What the solar panels produce goes to the devices first and then into the batteries, which help out when the panels
 * do not produce enough. If it is still not enough, every device gets the same share of what it needs and works more slowly.
 */
public final class EnergyNetwork {
    final List<EnergyBlockEntity> devices = new ArrayList<>();
    final List<BatteryBlockEntity> batteries = new ArrayList<>();
    final LongSet cables = new LongOpenHashSet();
    /** Chunks that were not loaded where the network goes on. */
    final LongSet unloadedChunks = new LongOpenHashSet();

    private float production;
    private float demand;
    private float supply = 1.0F;
    private boolean live;
    private boolean cablesUpdated;

    void tick(ServerLevel level) {
        production = 0.0F;
        demand = 0.0F;
        for (EnergyBlockEntity device : devices) {
            production += device.production();
            demand += device.demand();
        }
        float available = production;
        if (production >= demand) {
            charge(production - demand);
        } else {
            available += discharge(demand - production);
        }
        supply = demand <= 0.0F ? 1.0F : Math.min(1.0F, available / demand);
        boolean nowLive = available > 0.0F || stored() > 0.0F;
        if (nowLive != live || !cablesUpdated) {
            live = nowLive;
            cablesUpdated = true;
            cables.forEach(pos -> showPower(level, BlockPos.of(pos), live));
        }
        for (EnergyBlockEntity device : devices) {
            device.setSupply(device.demand() > 0.0F ? supply : 0.0F);
        }
    }

    /** Each battery counts as one device while it charges. */
    private void charge(float surplus) {
        List<BatteryBlockEntity> notFull = new ArrayList<>();
        for (BatteryBlockEntity battery : batteries) {
            boolean charging = surplus > 0.0F && battery.stored() < battery.capacity();
            battery.setActive(charging);
            if (charging) {
                notFull.add(battery);
            }
        }
        for (BatteryBlockEntity battery : notFull) {
            battery.add(Math.min(1.0F, surplus / notFull.size()));
        }
    }

    /** Takes the missing power from the batteries, in proportion to their charge, and returns what they gave. */
    private float discharge(float missing) {
        float stored = stored();
        float given = Math.min(missing, stored);
        for (BatteryBlockEntity battery : batteries) {
            battery.setActive(battery.stored() > 0.0F);
            if (stored > 0.0F) {
                battery.add(-given * battery.stored() / stored);
            }
        }
        return given;
    }

    static void showPower(ServerLevel level, BlockPos pos, boolean powered) {
        if (level.isLoaded(pos)) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof CableBlock && state.getValue(CableBlock.POWERED) != powered) {
                level.setBlock(pos, state.setValue(CableBlock.POWERED, powered), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }

    /** What all solar panels of the network produce now, in devices. */
    public float production() {
        return production;
    }

    /** What all devices of the network need now, without the batteries. */
    public float demand() {
        return demand;
    }

    /** Which part of their need the devices get, from 0 to 1. */
    public float supply() {
        return supply;
    }

    public boolean hasBatteries() {
        return !batteries.isEmpty();
    }

    public float stored() {
        float stored = 0.0F;
        for (BatteryBlockEntity battery : batteries) {
            stored += battery.stored();
        }
        return stored;
    }

    public float capacity() {
        float capacity = 0.0F;
        for (BatteryBlockEntity battery : batteries) {
            capacity += battery.capacity();
        }
        return capacity;
    }
}
