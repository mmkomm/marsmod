package de.unibremen.marsmod.energy;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.mojang.serialization.Codec;
import de.unibremen.marsmod.MarsMod;
import de.unibremen.marsmod.block.EnergyBlock;
import de.unibremen.marsmod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/** Where signal beacons are sending in a dimension, also in places that are not loaded. Saved with the world. */
public final class SignalBeacons extends SavedData {
    private static final Codec<SignalBeacons> CODEC = BlockPos.CODEC.listOf().xmap(SignalBeacons::new, b -> List.copyOf(b.sending));
    private static final SavedDataType<SignalBeacons> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(MarsMod.MODID, "signal_beacons"), () -> new SignalBeacons(List.of()), CODEC);

    private final Set<BlockPos> sending;

    private SignalBeacons(List<BlockPos> sending) {
        this.sending = new HashSet<>(sending);
    }

    public static SignalBeacons of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    public void set(BlockPos pos, boolean isSending) {
        if (isSending ? sending.add(pos.immutable()) : sending.remove(pos)) {
            setDirty();
        }
    }

    public Optional<BlockPos> nearest(ServerLevel level, BlockPos from) {
        // Commands can remove a beacon without telling it
        if (sending.removeIf(pos -> level.isLoaded(pos) && !isSending(level.getBlockState(pos)))) {
            setDirty();
        }
        return sending.stream().min(Comparator.comparingDouble(from::distSqr));
    }

    private static boolean isSending(BlockState state) {
        return state.is(ModBlocks.SIGNAL_BEACON) && state.getValue(EnergyBlock.ACTIVE);
    }
}
