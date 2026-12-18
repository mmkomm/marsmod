package de.unibremen.marsmod.block.entity;

import de.unibremen.marsmod.registry.ModBlockEntities;
import de.unibremen.marsmod.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The content of a box: 27 slots, with the screen of the mod. */
public class BoxBlockEntity extends ChestBlockEntity {
    public BoxBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BOX.get(), pos, state);
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.marsmod.box");
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new ChestMenu(ModMenus.BOX.get(), id, inventory, this, 3);
    }
}
