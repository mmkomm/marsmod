package de.unibremen.marsmod.registry;

import de.unibremen.marsmod.MarsMod;
import de.unibremen.marsmod.item.BatteryItem;
import de.unibremen.marsmod.item.NavigationToolItem;
import net.minecraft.world.item.BedItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SignItem;
import net.minecraft.world.item.ToolMaterial;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** All items of the mod, including the block items. */
public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MarsMod.MODID);

    public static final DeferredItem<BlockItem> REGOLITH_DRY = ITEMS.registerSimpleBlockItem("regolith_dry", ModBlocks.REGOLITH_DRY);
    public static final DeferredItem<BlockItem> REGOLITH_LOOSE = ITEMS.registerSimpleBlockItem("regolith_loose", ModBlocks.REGOLITH_LOOSE);
    public static final DeferredItem<BlockItem> ROCK = ITEMS.registerSimpleBlockItem("rock", ModBlocks.ROCK);
    public static final DeferredItem<BlockItem> ICE = ITEMS.registerSimpleBlockItem("ice", ModBlocks.ICE);

    // ---------- materials ----------
    public static final DeferredItem<Item> IRON = ITEMS.registerSimpleItem("iron");
    public static final DeferredItem<Item> SILICON = ITEMS.registerSimpleItem("silicon");
    public static final DeferredItem<Item> LIGHT_METAL = ITEMS.registerSimpleItem("light_metal");
    public static final DeferredItem<Item> PLASTIC = ITEMS.registerSimpleItem("plastic");
    /** Cannot be crafted, only found. */
    public static final DeferredItem<Item> ELECTRONICS = ITEMS.registerSimpleItem("electronics");

    // ---------- tanks ----------
    public static final DeferredItem<Item> EMPTY_TANK = tank("empty_tank");
    public static final DeferredItem<Item> WATER_TANK = tank("water_tank");
    public static final DeferredItem<Item> CARBON_DIOXIDE_TANK = tank("carbon_dioxide_tank");
    public static final DeferredItem<Item> OXYGEN_TANK = tank("oxygen_tank");
    public static final DeferredItem<Item> METHANE_TANK = tank("methane_tank");

    // ---------- tools ----------
    /** Like vanilla iron, repaired with the iron of Mars. */
    private static final ToolMaterial MARS_IRON = new ToolMaterial(ToolMaterial.IRON.incorrectBlocksForDrops(), ToolMaterial.IRON.durability(),
            ToolMaterial.IRON.speed(), ToolMaterial.IRON.attackDamageBonus(), ToolMaterial.IRON.enchantmentValue(), ModTags.MARS_TOOL_MATERIALS);
    public static final DeferredItem<ShovelItem> SHOVEL = ITEMS.registerItem("shovel", p -> new ShovelItem(MARS_IRON, 1.5F, -3.0F, p));
    /** The pickaxe of Mars. */
    public static final DeferredItem<Item> HAMMER = ITEMS.registerItem("hammer", p -> new Item(p.pickaxe(MARS_IRON, 1.0F, -2.8F)));
    public static final DeferredItem<BrushItem> BRUSH = ITEMS.registerItem("brush", p -> new BrushItem(p.durability(64)));

    // ---------- blocks for building ----------
    static {
        blockItems(ModBlocks.REGOLITH_COMPACT, ModBlocks.IRON_STORAGE, ModBlocks.SILICON_STORAGE, ModBlocks.LIGHT_METAL_STORAGE, ModBlocks.PLASTIC_STORAGE);
        family(ModBlocks.METAL);
        family(ModBlocks.COMPOSITE);
        family(ModBlocks.TRANSPARENT);
        blockItems(ModBlocks.TRANSPARENT_PANE);
        ModBlocks.PLASTIC.values().forEach(ModItems::family);
        blockItems(ModBlocks.PLASTIC_FENCE, ModBlocks.PLASTIC_FENCE_GATE, ModBlocks.PLASTIC_LADDER);
    }

    public static final DeferredItem<DoubleHighBlockItem> DOOR = ITEMS.registerItem("door",
            p -> new DoubleHighBlockItem(ModBlocks.DOOR.get(), p.useBlockDescriptionPrefix()));

    static {
        blockItems(ModBlocks.TRAPDOOR, ModBlocks.PLASTIC_PRESSURE_PLATE, ModBlocks.PLASTIC_BUTTON, ModBlocks.TRUSS, ModBlocks.LANTERN);
    }

    // ---------- furniture ----------
    public static final DeferredItem<BlockItem> BOX = ITEMS.registerSimpleBlockItem(ModBlocks.BOX);
    public static final DeferredItem<BedItem> BED = ITEMS.registerItem("bed", p -> new BedItem(ModBlocks.BED.get(), p.stacksTo(1).useBlockDescriptionPrefix()));
    public static final DeferredItem<SignItem> PLASTIC_SIGN = ITEMS.registerItem("plastic_sign",
            p -> new SignItem(ModBlocks.PLASTIC_SIGN.get(), ModBlocks.PLASTIC_WALL_SIGN.get(), p.stacksTo(16).useBlockDescriptionPrefix()));
    public static final DeferredItem<DoubleHighBlockItem> FLAG = ITEMS.registerItem("flag",
            p -> new DoubleHighBlockItem(ModBlocks.FLAG.get(), p.stacksTo(16).useBlockDescriptionPrefix()));

    // ---------- energy ----------
    public static final DeferredItem<BlockItem> SOLAR_PANEL = ITEMS.registerSimpleBlockItem(ModBlocks.SOLAR_PANEL);
    public static final DeferredItem<BlockItem> CABLE = ITEMS.registerSimpleBlockItem(ModBlocks.CABLE);
    public static final DeferredItem<BatteryItem> BATTERY = ITEMS.registerItem("battery", p -> new BatteryItem(ModBlocks.BATTERY.get(), p.useBlockDescriptionPrefix()));
    public static final DeferredItem<BlockItem> POWERED_LIGHT = ITEMS.registerSimpleBlockItem(ModBlocks.POWERED_LIGHT);
    public static final DeferredItem<BlockItem> SIGNAL_BEACON = ITEMS.registerSimpleBlockItem(ModBlocks.SIGNAL_BEACON);
    public static final DeferredItem<NavigationToolItem> NAVIGATION_TOOL = ITEMS.registerItem("navigation_tool", p -> new NavigationToolItem(p.stacksTo(1)));

    private static DeferredItem<Item> tank(String name) {
        return ITEMS.registerSimpleItem(name, p -> p.stacksTo(16));
    }

    private static void family(BuildingBlocks blocks) {
        blockItems(blocks.block(), blocks.stairs(), blocks.slab());
    }

    private static void blockItems(DeferredBlock<?>... blocks) {
        for (DeferredBlock<?> block : blocks) {
            ITEMS.registerSimpleBlockItem(block);
        }
    }

    private ModItems() {
    }
}
