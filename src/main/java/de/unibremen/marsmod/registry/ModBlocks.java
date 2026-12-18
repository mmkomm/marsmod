package de.unibremen.marsmod.registry;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.UnaryOperator;

import de.unibremen.marsmod.MarsMod;
import de.unibremen.marsmod.block.BatteryBlock;
import de.unibremen.marsmod.block.BoxBlock;
import de.unibremen.marsmod.block.CableBlock;
import de.unibremen.marsmod.block.EnergyBlock;
import de.unibremen.marsmod.block.FlagBlock;
import de.unibremen.marsmod.block.LampBlock;
import de.unibremen.marsmod.block.MarsLanternBlock;
import de.unibremen.marsmod.block.SignalBeaconBlock;
import de.unibremen.marsmod.block.SolarPanelBlock;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ColorRGBA;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.ColoredFallingBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** All blocks of the mod. */
public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MarsMod.MODID);

    /** Regolith colour from the item list (c87235), also used for the falling dust. */
    private static final int REGOLITH_COLOR = 0xC87235;

    /** Stays in place like dirt; the top is cracked. Drops loose regolith. */
    public static final DeferredBlock<Block> REGOLITH_DRY = BLOCKS.registerSimpleBlock("regolith_dry",
            p -> p.mapColor(MapColor.COLOR_ORANGE).strength(0.5F).sound(SoundType.SAND));

    /** Falls like sand. */
    public static final DeferredBlock<ColoredFallingBlock> REGOLITH_LOOSE = BLOCKS.registerBlock("regolith_loose",
            p -> new ColoredFallingBlock(new ColorRGBA(REGOLITH_COLOR), p),
            p -> p.mapColor(MapColor.COLOR_ORANGE).instrument(NoteBlockInstrument.SNARE).strength(0.5F).sound(SoundType.SAND));

    /** Like vanilla stone, but drops itself. */
    public static final DeferredBlock<Block> ROCK = BLOCKS.registerSimpleBlock("rock",
            p -> p.mapColor(MapColor.TERRACOTTA_LIGHT_GRAY).instrument(NoteBlockInstrument.BASEDRUM)
                    .requiresCorrectToolForDrops().strength(1.5F, 6.0F).sound(SoundType.STONE));

    /** Slippery like vanilla ice, but a plain block: no random ticks, so it never melts, and it drops itself. */
    public static final DeferredBlock<Block> ICE = BLOCKS.registerSimpleBlock("ice",
            p -> p.mapColor(MapColor.ICE).friction(0.98F).strength(0.5F).sound(SoundType.GLASS));

    /** Pressed from loose regolith, for building. */
    public static final DeferredBlock<Block> REGOLITH_COMPACT = BLOCKS.registerSimpleBlock("regolith_compact",
            p -> p.mapColor(MapColor.COLOR_ORANGE).strength(0.6F).sound(SoundType.GRAVEL));

    // ---------- storage blocks: nine items of the material ----------
    public static final DeferredBlock<Block> IRON_STORAGE = BLOCKS.registerSimpleBlock("iron_storage", p -> metal(p, MapColor.RAW_IRON));
    public static final DeferredBlock<Block> SILICON_STORAGE = BLOCKS.registerSimpleBlock("silicon_storage", p -> metal(p, MapColor.COLOR_GRAY));
    public static final DeferredBlock<Block> LIGHT_METAL_STORAGE = BLOCKS.registerSimpleBlock("light_metal_storage", p -> metal(p, MapColor.METAL));
    public static final DeferredBlock<Block> PLASTIC_STORAGE = BLOCKS.registerSimpleBlock("plastic_storage", p -> plastic(p, MapColor.WARPED_WART_BLOCK));

    // ---------- building blocks ----------
    public static final BuildingBlocks METAL = family("metal_block", "metal", Block::new, p -> metal(p, MapColor.METAL));
    public static final BuildingBlocks COMPOSITE = family("composite_block", "composite", Block::new, p -> metal(p, MapColor.METAL));
    /** Like glass, but it drops itself. */
    public static final BuildingBlocks TRANSPARENT = family("transparent_block", "transparent", TransparentBlock::new, ModBlocks::transparent);
    public static final DeferredBlock<IronBarsBlock> TRANSPARENT_PANE = BLOCKS.registerBlock("transparent_pane", IronBarsBlock::new, ModBlocks::transparent);
    public static final Map<PlasticColor, BuildingBlocks> PLASTIC = plasticBlocks();

    public static final DeferredBlock<FenceBlock> PLASTIC_FENCE = BLOCKS.registerBlock("plastic_fence", FenceBlock::new, p -> plastic(p, MapColor.SNOW));
    public static final DeferredBlock<FenceGateBlock> PLASTIC_FENCE_GATE = BLOCKS.registerBlock("plastic_fence_gate",
            p -> new FenceGateBlock(p, SoundEvents.IRON_TRAPDOOR_OPEN, SoundEvents.IRON_TRAPDOOR_CLOSE), p -> plastic(p, MapColor.SNOW).forceSolidOn());
    public static final DeferredBlock<LadderBlock> PLASTIC_LADDER = BLOCKS.registerBlock("plastic_ladder", LadderBlock::new,
            p -> p.forceSolidOff().strength(0.4F).sound(SoundType.LADDER).noOcclusion().pushReaction(PushReaction.DESTROY));

    /** Doors and trapdoors open by hand, as there is no redstone on Mars, with the sound of released pressure. */
    private static final BlockSetType BASE = BlockSetType.register(new BlockSetType(MarsMod.MODID + ":base", true, true, false,
            BlockSetType.PressurePlateSensitivity.EVERYTHING, SoundType.METAL,
            ModSounds.DOOR_CLOSE, ModSounds.DOOR_OPEN, ModSounds.DOOR_CLOSE, ModSounds.DOOR_OPEN,
            SoundEvents.METAL_PRESSURE_PLATE_CLICK_OFF, SoundEvents.METAL_PRESSURE_PLATE_CLICK_ON,
            SoundEvents.STONE_BUTTON_CLICK_OFF, SoundEvents.STONE_BUTTON_CLICK_ON));
    public static final DeferredBlock<DoorBlock> DOOR = BLOCKS.registerBlock("door", p -> new DoorBlock(BASE, p),
            p -> p.mapColor(MapColor.METAL).strength(3.0F).noOcclusion().pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<TrapDoorBlock> TRAPDOOR = BLOCKS.registerBlock("trapdoor", p -> new TrapDoorBlock(BASE, p),
            p -> p.mapColor(MapColor.METAL).strength(3.0F).noOcclusion().isValidSpawn((state, level, pos, type) -> false));
    public static final DeferredBlock<PressurePlateBlock> PLASTIC_PRESSURE_PLATE = BLOCKS.registerBlock("plastic_pressure_plate",
            p -> new PressurePlateBlock(BASE, p), p -> p.mapColor(MapColor.SNOW).forceSolidOn().noCollision().strength(0.5F).pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<ButtonBlock> PLASTIC_BUTTON = BLOCKS.registerBlock("plastic_button", p -> new ButtonBlock(BASE, 20, p),
            p -> p.noCollision().strength(0.5F).pushReaction(PushReaction.DESTROY));

    /** Open framework for towers and roofs. */
    public static final DeferredBlock<Block> TRUSS = BLOCKS.registerSimpleBlock("truss", p -> metal(p, MapColor.METAL).noOcclusion()
            .isValidSpawn((state, level, pos, type) -> false).isRedstoneConductor((state, level, pos) -> false)
            .isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false));
    /** Small lamp that replaces the torch; it needs no power. */
    public static final DeferredBlock<MarsLanternBlock> LANTERN = BLOCKS.registerBlock("lantern", MarsLanternBlock::new,
            p -> p.mapColor(MapColor.SNOW).noCollision().instabreak().lightLevel(state -> 14).sound(SoundType.LANTERN).pushReaction(PushReaction.DESTROY));

    // ---------- furniture ----------
    private static final WoodType PLASTIC_SIGN_TYPE = WoodType.register(new WoodType(MarsMod.MODID + ":plastic", BASE, SoundType.METAL, SoundType.METAL,
            SoundEvents.IRON_TRAPDOOR_CLOSE, SoundEvents.IRON_TRAPDOOR_OPEN));
    public static final DeferredBlock<StandingSignBlock> PLASTIC_SIGN = BLOCKS.registerBlock("plastic_sign", p -> new StandingSignBlock(PLASTIC_SIGN_TYPE, p), ModBlocks::sign);
    public static final DeferredBlock<WallSignBlock> PLASTIC_WALL_SIGN = BLOCKS.registerBlock("plastic_wall_sign", p -> new WallSignBlock(PLASTIC_SIGN_TYPE, p),
            p -> sign(p).overrideLootTable(PLASTIC_SIGN.get().getLootTable()).overrideDescription(PLASTIC_SIGN.get().getDescriptionId()));
    public static final DeferredBlock<FlagBlock> FLAG = BLOCKS.registerBlock("flag", FlagBlock::new,
            p -> p.mapColor(MapColor.METAL).strength(1.0F).sound(SoundType.METAL).noOcclusion().noCollision().pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<BedBlock> BED = BLOCKS.registerBlock("bed", p -> new BedBlock(DyeColor.BLACK, p),
            p -> p.mapColor(MapColor.COLOR_BLACK).strength(0.4F).sound(SoundType.METAL).noOcclusion().pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<BoxBlock> BOX = BLOCKS.registerBlock("box", BoxBlock::new, p -> plastic(p, MapColor.SNOW));

    // ---------- energy ----------
    public static final DeferredBlock<CableBlock> CABLE = BLOCKS.registerBlock("cable", CableBlock::new,
            p -> p.mapColor(MapColor.COLOR_BLACK).noCollision().instabreak().sound(SoundType.METAL).pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<SolarPanelBlock> SOLAR_PANEL = BLOCKS.registerBlock("solar_panel", SolarPanelBlock::new,
            p -> p.mapColor(MapColor.COLOR_BLACK).strength(1.5F).sound(SoundType.METAL).noOcclusion());
    public static final DeferredBlock<BatteryBlock> BATTERY = BLOCKS.registerBlock("battery", BatteryBlock::new, p -> metal(p, MapColor.SNOW));
    public static final DeferredBlock<LampBlock> POWERED_LIGHT = BLOCKS.registerBlock("powered_light", LampBlock::new,
            p -> p.mapColor(MapColor.SNOW).strength(0.6F).sound(SoundType.GLASS).lightLevel(state -> state.getValue(EnergyBlock.ACTIVE) ? 15 : 0));
    public static final DeferredBlock<SignalBeaconBlock> SIGNAL_BEACON = BLOCKS.registerBlock("signal_beacon", SignalBeaconBlock::new,
            p -> p.mapColor(MapColor.SNOW).strength(0.8F).sound(SoundType.METAL).noOcclusion());

    private static BlockBehaviour.Properties sign(BlockBehaviour.Properties p) {
        return p.mapColor(MapColor.SNOW).forceSolidOn().noCollision().strength(1.0F);
    }

    private static BlockBehaviour.Properties metal(BlockBehaviour.Properties p, MapColor color) {
        return p.mapColor(color).requiresCorrectToolForDrops().strength(3.0F, 6.0F).sound(SoundType.METAL);
    }

    /** Light: it can also be mined by hand. */
    private static BlockBehaviour.Properties plastic(BlockBehaviour.Properties p, MapColor color) {
        return p.mapColor(color).strength(1.5F, 3.0F).sound(SoundType.METAL);
    }

    private static BlockBehaviour.Properties transparent(BlockBehaviour.Properties p) {
        return p.strength(0.6F).sound(SoundType.GLASS).noOcclusion().isValidSpawn((state, level, pos, type) -> false)
                .isRedstoneConductor((state, level, pos) -> false).isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false);
    }

    private static <B extends Block> BuildingBlocks family(String blockName, String name, Function<BlockBehaviour.Properties, B> factory,
            UnaryOperator<BlockBehaviour.Properties> properties) {
        DeferredBlock<B> block = BLOCKS.registerBlock(blockName, factory, properties);
        return new BuildingBlocks(block,
                BLOCKS.registerBlock(name + "_stairs", p -> new StairBlock(block.get().defaultBlockState(), p), properties),
                BLOCKS.registerBlock(name + "_slab", SlabBlock::new, properties));
    }

    private static Map<PlasticColor, BuildingBlocks> plasticBlocks() {
        Map<PlasticColor, BuildingBlocks> blocks = new EnumMap<>(PlasticColor.class);
        for (PlasticColor color : PlasticColor.values()) {
            String name = color.id() + "_plastic";
            blocks.put(color, family(name, name, Block::new, p -> plastic(p, color.mapColor())));
        }
        return Collections.unmodifiableMap(blocks);
    }

    private ModBlocks() {
    }
}
