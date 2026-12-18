package de.unibremen.marsmod.energy;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import de.unibremen.marsmod.MarsMod;
import de.unibremen.marsmod.block.CableBlock;
import de.unibremen.marsmod.block.entity.BatteryBlockEntity;
import de.unibremen.marsmod.block.entity.EnergyBlockEntity;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jspecify.annotations.Nullable;

/** The energy networks of one dimension. A network is only worked out again when something in it changes. */
@EventBusSubscriber(modid = MarsMod.MODID)
public final class EnergyNetworks {
    private static final int MAX_SIZE = 8192;
    private static final Map<ServerLevel, EnergyNetworks> LEVELS = new HashMap<>();

    private final ServerLevel level;
    private final Set<EnergyNetwork> networks = new LinkedHashSet<>();
    private final Long2ObjectMap<EnergyNetwork> byPosition = new Long2ObjectOpenHashMap<>();
    /** Devices that are waiting for their network. */
    private final Set<EnergyBlockEntity> pending = new LinkedHashSet<>();
    /** Cables of networks that were taken apart: they go dark if they end up without one. */
    private final LongSet looseCables = new LongOpenHashSet();

    private EnergyNetworks(ServerLevel level) {
        this.level = level;
    }

    public static void add(ServerLevel level, EnergyBlockEntity device) {
        LEVELS.computeIfAbsent(level, EnergyNetworks::new).pending.add(device);
        changed(level, device.getBlockPos());
    }

    public static void remove(ServerLevel level, EnergyBlockEntity device) {
        changed(level, device.getBlockPos());
        if (LEVELS.get(level) instanceof EnergyNetworks networks) {
            networks.pending.remove(device);
        }
    }

    /** Something was built or removed here: takes the networks around it apart, to be worked out again in the next tick. */
    public static void changed(ServerLevel level, BlockPos pos) {
        if (LEVELS.get(level) instanceof EnergyNetworks networks) {
            for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
                EnergyNetwork network = networks.byPosition.get(near.asLong());
                if (network != null) {
                    networks.takeApart(network);
                }
            }
        }
    }

    /** The network of the device or cable at this place. */
    public static @Nullable EnergyNetwork at(ServerLevel level, BlockPos pos) {
        return LEVELS.get(level) instanceof EnergyNetworks networks ? networks.byPosition.get(pos.asLong()) : null;
    }

    private void takeApart(EnergyNetwork network) {
        if (!networks.remove(network)) {
            return;
        }
        for (EnergyBlockEntity device : network.devices) {
            byPosition.remove(device.getBlockPos().asLong());
            if (!device.isRemoved()) {
                pending.add(device);
            }
        }
        network.cables.forEach(byPosition::remove);
        looseCables.addAll(network.cables);
    }

    private void tick() {
        while (!pending.isEmpty()) {
            EnergyBlockEntity device = pending.iterator().next();
            pending.remove(device);
            if (!device.isRemoved() && !byPosition.containsKey(device.getBlockPos().asLong())) {
                build(device.getBlockPos());
            }
        }
        if (!looseCables.isEmpty()) {
            looseCables.forEach(pos -> {
                if (!byPosition.containsKey(pos)) {
                    EnergyNetwork.showPower(level, BlockPos.of(pos), false);
                }
            });
            looseCables.clear();
        }
        for (EnergyNetwork network : List.copyOf(networks)) {
            network.tick(level);
        }
    }

    private void build(BlockPos start) {
        EnergyNetwork network = new EnergyNetwork();
        ArrayDeque<BlockPos> open = new ArrayDeque<>(List.of(start));
        LongSet seen = new LongOpenHashSet();
        seen.add(start.asLong());
        List<BlockPos> next = new ArrayList<>();
        while (!open.isEmpty() && network.cables.size() + network.devices.size() < MAX_SIZE) {
            BlockPos pos = open.poll();
            if (!level.isLoaded(pos)) {
                network.unloadedChunks.add(ChunkPos.containing(pos).pack());
                continue;
            }
            BlockState state = level.getBlockState(pos);
            next.clear();
            if (state.getBlock() instanceof CableBlock) {
                network.cables.add(pos.asLong());
                CableBlock.collectConnections(level, pos, state, next);
            } else if (level.getBlockEntity(pos) instanceof EnergyBlockEntity device) {
                network.devices.add(device);
                if (device instanceof BatteryBlockEntity battery) {
                    network.batteries.add(battery);
                }
                for (Direction direction : Direction.values()) {
                    next.add(pos.relative(direction));
                }
            } else {
                continue;
            }
            EnergyNetwork other = byPosition.get(pos.asLong());
            if (other != null) {        // reached from a chunk that was not loaded before
                takeApart(other);
            }
            for (BlockPos neighbour : next) {
                if (seen.add(neighbour.asLong())) {
                    open.add(neighbour);
                }
            }
        }
        network.cables.forEach(pos -> byPosition.put(pos, network));
        network.devices.forEach(device -> byPosition.put(device.getBlockPos().asLong(), network));
        networks.add(network);
    }

    @SubscribeEvent
    static void tick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level && LEVELS.get(level) instanceof EnergyNetworks networks) {
            networks.tick();
        }
    }

    @SubscribeEvent
    static void chunkLoaded(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && LEVELS.get(level) instanceof EnergyNetworks networks) {
            long chunk = event.getChunk().getPos().pack();
            networks.networks.stream().filter(n -> n.unloadedChunks.contains(chunk)).toList().forEach(networks::takeApart);
        }
    }

    @SubscribeEvent
    static void levelUnloaded(LevelEvent.Unload event) {
        LEVELS.remove(event.getLevel());
    }
}
