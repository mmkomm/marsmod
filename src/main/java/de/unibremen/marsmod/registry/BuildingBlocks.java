package de.unibremen.marsmod.registry;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.neoforged.neoforge.registries.DeferredBlock;

/** A building block with its stairs and its slab. */
public record BuildingBlocks(DeferredBlock<? extends Block> block, DeferredBlock<StairBlock> stairs, DeferredBlock<SlabBlock> slab) {
}
