package de.unibremen.marsmod.registry;

import de.unibremen.marsmod.MarsMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/** Tags of the mod (data/marsmod/tags). */
public final class ModTags {
    /** The blocks of the Mars terrain: carvers cut them, and the rock clusters may replace them. */
    public static final TagKey<Block> MARS_TERRAIN = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(MarsMod.MODID, "mars_terrain"));

    /** What the tools of Mars are repaired with. */
    public static final TagKey<Item> MARS_TOOL_MATERIALS = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MarsMod.MODID, "mars_tool_materials"));

    private ModTags() {
    }
}
