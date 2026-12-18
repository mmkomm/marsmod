package de.unibremen.marsmod.block;

import java.util.Locale;
import java.util.function.BiFunction;

import com.mojang.serialization.MapCodec;
import de.unibremen.marsmod.block.entity.BatteryBlockEntity;
import de.unibremen.marsmod.block.entity.EnergyBlockEntity;
import de.unibremen.marsmod.energy.EnergyNetwork;
import de.unibremen.marsmod.energy.EnergyNetworks;
import de.unibremen.marsmod.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** A block with an {@link EnergyBlockEntity}. Without a screen, a right click tells how the energy network is doing. */
public abstract class EnergyBlock extends BaseEntityBlock {
    /** Working: the panel gets sun, the battery is charging or giving power, the lamp is on. */
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    private final BiFunction<BlockPos, BlockState, ? extends EnergyBlockEntity> blockEntity;

    protected EnergyBlock(BiFunction<BlockPos, BlockState, ? extends EnergyBlockEntity> blockEntity, BlockBehaviour.Properties properties) {
        super(properties);
        this.blockEntity = blockEntity;
        registerDefaultState(stateDefinition.any().setValue(ACTIVE, false));
    }

    /** The sound it makes while it is active. */
    protected @Nullable SoundEvent activeSound() {
        return null;
    }

    @Override
    protected abstract MapCodec<? extends EnergyBlock> codec();

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return blockEntity.apply(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        SoundEvent sound = activeSound();
        return level.isClientSide() && sound != null ? (l, pos, current, entity) -> {
            if (current.getValue(ACTIVE)) {
                ModSounds.playLoop(sound, entity);
            }
        } : null;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        tellPower(level, pos, player);
        return InteractionResult.SUCCESS;
    }

    /** Shows what the network at this place produces, needs and has stored. */
    static void tellPower(Level level, BlockPos pos, Player player) {
        if (level instanceof ServerLevel server) {
            EnergyNetwork network = EnergyNetworks.at(server, pos);
            MutableComponent message = Component.empty();
            if (level.getBlockEntity(pos) instanceof BatteryBlockEntity battery) {
                message.append(Component.translatable("message.marsmod.battery", Math.round(100.0F * battery.charge())));
            }
            if (network == null) {
                message.append(Component.translatable("message.marsmod.power.none"));
            } else {
                message.append(Component.translatable("message.marsmod.power", number(network.production()), number(network.demand())));
                if (network.hasBatteries()) {
                    message.append(Component.translatable("message.marsmod.power.batteries", Math.round(100.0F * network.stored() / network.capacity())));
                }
            }
            player.sendOverlayMessage(message);
        }
    }

    private static String number(float value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ACTIVE);
    }
}
