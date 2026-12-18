package de.unibremen.marsmod.block;

import java.util.Optional;

import com.mojang.serialization.MapCodec;
import de.unibremen.marsmod.block.entity.BoxBlockEntity;
import de.unibremen.marsmod.registry.ModBlockEntities;
import de.unibremen.marsmod.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoubleBlockCombiner;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** The chest of Mars, made of plastic. Two of them side by side make a large box. */
public class BoxBlock extends ChestBlock {
    public static final MapCodec<BoxBlock> CODEC = simpleCodec(BoxBlock::new);

    private static final DoubleBlockCombiner.Combiner<ChestBlockEntity, Optional<MenuProvider>> MENU = new DoubleBlockCombiner.Combiner<>() {
        @Override
        public Optional<MenuProvider> acceptDouble(ChestBlockEntity first, ChestBlockEntity second) {
            Component title = first.hasCustomName() ? first.getDisplayName()
                    : second.hasCustomName() ? second.getDisplayName() : Component.translatable("container.marsmod.large_box");
            return Optional.of(new SimpleMenuProvider((id, inventory, player) -> {
                if (!first.canOpen(player) || !second.canOpen(player)) {
                    return null;
                }
                first.unpackLootTable(player);
                second.unpackLootTable(player);
                return new ChestMenu(ModMenus.LARGE_BOX.get(), id, inventory, new CompoundContainer(first, second), 6);
            }, title));
        }

        @Override
        public Optional<MenuProvider> acceptSingle(ChestBlockEntity single) {
            return Optional.of(single);
        }

        @Override
        public Optional<MenuProvider> acceptNone() {
            return Optional.empty();
        }
    };

    public BoxBlock(BlockBehaviour.Properties properties) {
        super(ModBlockEntities.BOX::get, SoundEvents.COPPER_CHEST_OPEN, SoundEvents.COPPER_CHEST_CLOSE, properties);
    }

    @Override
    public MapCodec<BoxBlock> codec() {
        return CODEC;
    }

    @Override
    protected @Nullable MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
        return combine(state, level, pos, false).apply(MENU).orElse(null);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BoxBlockEntity(pos, state);
    }
}
