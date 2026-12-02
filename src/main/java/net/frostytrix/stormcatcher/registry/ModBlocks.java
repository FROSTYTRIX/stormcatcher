package net.frostytrix.stormcatcher.registry;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.block.AeolianTurbineBlock;
import net.frostytrix.stormcatcher.block.ArcFurnaceBlock;
import net.frostytrix.stormcatcher.block.ArcLampBlock;
import net.frostytrix.stormcatcher.block.BoltBeaconBlock;
import net.frostytrix.stormcatcher.block.BuddingFulguriteBlock;
import net.frostytrix.stormcatcher.block.CapacitorBankBlock;
import net.frostytrix.stormcatcher.block.CopperCableBlock;
import net.frostytrix.stormcatcher.block.ElectrifiedCauldronBlock;
import net.frostytrix.stormcatcher.block.ElectrifiedDoorBlock;
import net.frostytrix.stormcatcher.block.ElectrifiedTrapdoorBlock;
import net.frostytrix.stormcatcher.block.ElectroFishingSnareBlock;
import net.frostytrix.stormcatcher.block.FulguriteGlassBlock;
import net.frostytrix.stormcatcher.block.FulguriteGlassPaneBlock;
import net.frostytrix.stormcatcher.block.FulguriteLensBlock;
import net.frostytrix.stormcatcher.block.GroundingRodBlock;
import net.frostytrix.stormcatcher.block.IonizedCapacitorBlock;
import net.frostytrix.stormcatcher.block.LeydenJarBlock;
import net.frostytrix.stormcatcher.block.LightningDetectorBlock;
import net.frostytrix.stormcatcher.block.ModWoodTypes;
import net.frostytrix.stormcatcher.block.NimbusBlock;
import net.frostytrix.stormcatcher.block.PlasmaGlobeBlock;
import net.frostytrix.stormcatcher.block.RainCondenserBlock;
import net.frostytrix.stormcatcher.block.ScorchedGrassBlock;
import net.frostytrix.stormcatcher.block.ScorchedStoneBlock;
import net.frostytrix.stormcatcher.block.ShockFenceBlock;
import net.frostytrix.stormcatcher.block.SparkGapBlock;
import net.frostytrix.stormcatcher.block.StormAnvilBlock;
import net.frostytrix.stormcatcher.block.StormBarometerBlock;
import net.frostytrix.stormcatcher.block.StormCollectorBlock;
import net.frostytrix.stormcatcher.block.StormTilledSoilBlock;
import net.frostytrix.stormcatcher.block.StormTransformerBlock;
import net.frostytrix.stormcatcher.block.TempestEngineBlock;
import net.frostytrix.stormcatcher.block.TeslaCoilBlock;
import net.frostytrix.stormcatcher.block.TeslaReceiverBlock;
import net.frostytrix.stormcatcher.block.TeslaTowerBlock;
import net.frostytrix.stormcatcher.block.TreadmillBlock;
import net.frostytrix.stormcatcher.block.VanDeGraaffGeneratorBlock;
import net.frostytrix.stormcatcher.block.WeatherVaneBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ColorRGBA;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.ColoredFallingBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Stormcatcher.MOD_ID);

    /** Lightning-fused sand glass. Forms where lightning strikes sand and in veins under deserts and beaches. */
    public static final DeferredBlock<Block> FULGURITE = BLOCKS.registerBlock("fulgurite", Block::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SAND)
                    .instrument(NoteBlockInstrument.HAT)
                    .strength(1.5F, 3.0F)
                    .sound(SoundType.AMETHYST)
                    .requiresCorrectToolForDrops());

    public static final DeferredBlock<Block> POLISHED_FULGURITE = BLOCKS.registerBlock("polished_fulgurite", Block::new,
            polishedFulgurite().lightLevel(state -> 4));

    public static final DeferredBlock<StormCollectorBlock> STORM_COLLECTOR = BLOCKS.registerBlock("storm_collector", StormCollectorBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(3.0F, 6.0F)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()
                    .lightLevel(state -> state.getValue(StormCollectorBlock.LEVEL) * 3));

    public static final DeferredBlock<StormBarometerBlock> STORM_BAROMETER = BLOCKS.registerBlock("storm_barometer", StormBarometerBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(0.2F)
                    .sound(SoundType.WOOD)
                    .ignitedByLava());

    public static final DeferredBlock<GroundingRodBlock> GROUNDING_ROD = BLOCKS.registerBlock("grounding_rod", GroundingRodBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0F, 6.0F)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .noOcclusion());

    public static final DeferredBlock<LightningDetectorBlock> LIGHTNING_DETECTOR = BLOCKS.registerBlock("lightning_detector",
            LightningDetectorBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(3.0F, 6.0F)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> state.getValue(LightningDetectorBlock.POWER) > 0 ? 7 : 0));

    /** Grows fulgurite crystals, but only when lightning charges it. Drops nothing, like budding amethyst. */
    public static final DeferredBlock<BuddingFulguriteBlock> BUDDING_FULGURITE = BLOCKS.registerBlock("budding_fulgurite",
            BuddingFulguriteBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN)
                    .strength(1.5F)
                    .sound(SoundType.AMETHYST)
                    .requiresCorrectToolForDrops()
                    .pushReaction(PushReaction.DESTROY));

    public static final DeferredBlock<AmethystClusterBlock> FULGURITE_BUD = BLOCKS.registerBlock("fulgurite_bud",
            properties -> new AmethystClusterBlock(3.0F, 4.0F, properties),
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN)
                    .forceSolidOn()
                    .noOcclusion()
                    .strength(1.5F)
                    .sound(SoundType.SMALL_AMETHYST_BUD)
                    .lightLevel(state -> 1)
                    .pushReaction(PushReaction.DESTROY));

    public static final DeferredBlock<AmethystClusterBlock> FULGURITE_CLUSTER = BLOCKS.registerBlock("fulgurite_cluster",
            properties -> new AmethystClusterBlock(7.0F, 3.0F, properties),
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN)
                    .forceSolidOn()
                    .noOcclusion()
                    .strength(1.5F)
                    .sound(SoundType.AMETHYST_CLUSTER)
                    .lightLevel(state -> 5)
                    .pushReaction(PushReaction.DESTROY));

    // ------------------------------------------------------------------------------------------------ building set

    public static final DeferredBlock<StairBlock> POLISHED_FULGURITE_STAIRS = BLOCKS.registerBlock("polished_fulgurite_stairs",
            properties -> new StairBlock(POLISHED_FULGURITE.get().defaultBlockState(), properties), polishedFulgurite());

    public static final DeferredBlock<SlabBlock> POLISHED_FULGURITE_SLAB = BLOCKS.registerBlock("polished_fulgurite_slab",
            SlabBlock::new, polishedFulgurite());

    public static final DeferredBlock<WallBlock> POLISHED_FULGURITE_WALL = BLOCKS.registerBlock("polished_fulgurite_wall",
            WallBlock::new, polishedFulgurite().forceSolidOn());

    public static final DeferredBlock<Block> FULGURITE_BRICKS = BLOCKS.registerBlock("fulgurite_bricks", Block::new, polishedFulgurite());

    public static final DeferredBlock<StairBlock> FULGURITE_BRICK_STAIRS = BLOCKS.registerBlock("fulgurite_brick_stairs",
            properties -> new StairBlock(FULGURITE_BRICKS.get().defaultBlockState(), properties), polishedFulgurite());

    public static final DeferredBlock<SlabBlock> FULGURITE_BRICK_SLAB = BLOCKS.registerBlock("fulgurite_brick_slab",
            SlabBlock::new, polishedFulgurite());

    public static final DeferredBlock<WallBlock> FULGURITE_BRICK_WALL = BLOCKS.registerBlock("fulgurite_brick_wall",
            WallBlock::new, polishedFulgurite().forceSolidOn());

    /** The bolt carved into its face glows faintly. */
    public static final DeferredBlock<Block> CHISELED_FULGURITE = BLOCKS.registerBlock("chiseled_fulgurite", Block::new,
            polishedFulgurite().lightLevel(state -> 6));

    /** Smoky, translucent glass smelted from raw fulgurite. It flickers with light when lightning strikes nearby. */
    public static final DeferredBlock<FulguriteGlassBlock> FULGURITE_GLASS = BLOCKS.registerBlock("fulgurite_glass", FulguriteGlassBlock::new,
            fulguriteGlass().isValidSpawn(ModBlocks::neverSpawn)
                    .isRedstoneConductor(ModBlocks::never)
                    .isSuffocating(ModBlocks::never)
                    .isViewBlocking(ModBlocks::never)
                    .lightLevel(ModBlocks::flickerLight));

    public static final DeferredBlock<FulguriteGlassPaneBlock> FULGURITE_GLASS_PANE = BLOCKS.registerBlock("fulgurite_glass_pane",
            FulguriteGlassPaneBlock::new, fulguriteGlass().lightLevel(ModBlocks::flickerLight));

    public static final DeferredBlock<Block> FULGURITE_TILES = BLOCKS.registerBlock("fulgurite_tiles", Block::new, polishedFulgurite());

    public static final DeferredBlock<StairBlock> FULGURITE_TILE_STAIRS = BLOCKS.registerBlock("fulgurite_tile_stairs",
            properties -> new StairBlock(FULGURITE_TILES.get().defaultBlockState(), properties), polishedFulgurite());

    public static final DeferredBlock<SlabBlock> FULGURITE_TILE_SLAB = BLOCKS.registerBlock("fulgurite_tile_slab",
            SlabBlock::new, polishedFulgurite());

    public static final DeferredBlock<WallBlock> FULGURITE_TILE_WALL = BLOCKS.registerBlock("fulgurite_tile_wall",
            WallBlock::new, polishedFulgurite().forceSolidOn());

    /** A column of polished fulgurite with a bolt running up its core. */
    public static final DeferredBlock<RotatedPillarBlock> FULGURITE_PILLAR = BLOCKS.registerBlock("fulgurite_pillar",
            RotatedPillarBlock::new, polishedFulgurite().lightLevel(state -> 4));

    /** Burns storm charge for light 15 and keeps natural monster spawns away while lit. */
    public static final DeferredBlock<ArcLampBlock> ARC_LAMP = BLOCKS.registerBlock("arc_lamp", ArcLampBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_BLUE)
                    .instrument(NoteBlockInstrument.HAT)
                    .strength(0.6F)
                    .sound(SoundType.COPPER)
                    .lightLevel(state -> ArcLampBlock.isLit(state) ? 15 : 0));

    /** A turret that spends storm charge zapping monsters. */
    public static final DeferredBlock<TeslaCoilBlock> TESLA_COIL = BLOCKS.registerBlock("tesla_coil", TeslaCoilBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(3.0F, 6.0F)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()
                    .lightLevel(state -> state.getValue(TeslaCoilBlock.CHARGED) ? 5 : 0));

    /** Stackable storm battery: towers fill from the bottom; redstone locks it. */
    public static final DeferredBlock<CapacitorBankBlock> CAPACITOR_BANK = BLOCKS.registerBlock("capacitor_bank", CapacitorBankBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(3.0F, 6.0F)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> state.getValue(CapacitorBankBlock.LEVEL) * 2));

    /** Hand-cranked charge, paid for in hunger. */
    public static final DeferredBlock<VanDeGraaffGeneratorBlock> VAN_DE_GRAAFF_GENERATOR = BLOCKS.registerBlock("van_de_graaff_generator",
            VanDeGraaffGeneratorBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(2.5F, 6.0F)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()
                    .lightLevel(state -> state.getValue(VanDeGraaffGeneratorBlock.CHARGED) ? 4 : 0));

    /** Solid cloud: soft to land on from any height. */
    public static final DeferredBlock<NimbusBlock> NIMBUS = BLOCKS.registerBlock("nimbus", NimbusBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SNOW)
                    .strength(0.2F)
                    .sound(SoundType.WOOL)
                    .noOcclusion()
                    .isValidSpawn(ModBlocks::neverSpawn)
                    .isRedstoneConductor(ModBlocks::never)
                    .isSuffocating(ModBlocks::never)
                    .isViewBlocking(ModBlocks::never));

    /** Completes a Storm Array when set on a collector ringed by lightning rods. No collision, so rain gets through. */
    public static final DeferredBlock<FulguriteLensBlock> FULGURITE_LENS = BLOCKS.registerBlock("fulgurite_lens", FulguriteLensBlock::new,
            fulguriteGlass().noCollission().lightLevel(state -> 7));

    /** Underwater fishing machine that stuns fish with a pulse of charge. */
    public static final DeferredBlock<ElectroFishingSnareBlock> ELECTRO_FISHING_SNARE = BLOCKS.registerBlock("electro_fishing_snare",
            ElectroFishingSnareBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(2.5F, 6.0F)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .noOcclusion());

    /** Decorative globe of violet filaments that reach for your hand. */
    public static final DeferredBlock<PlasmaGlobeBlock> PLASMA_GLOBE = BLOCKS.registerBlock("plasma_globe", PlasmaGlobeBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .strength(0.5F)
                    .sound(SoundType.GLASS)
                    .noOcclusion()
                    .lightLevel(state -> 8));

    /** Turns storm charge into NeoForge Energy for other mods' machines. */
    public static final DeferredBlock<StormTransformerBlock> STORM_TRANSFORMER = BLOCKS.registerBlock("storm_transformer", StormTransformerBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(3.0F, 6.0F)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops());

    /** The Storm Grid: carries charge between machines; oxidizes unless waxed. */
    public static final DeferredBlock<CopperCableBlock> COPPER_CABLE = BLOCKS.registerBlock("copper_cable", CopperCableBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(1.5F, 6.0F)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .noOcclusion());

    /** Smelts with an arc, on storm charge instead of fuel. */
    public static final DeferredBlock<ArcFurnaceBlock> ARC_FURNACE = BLOCKS.registerBlock("arc_furnace", ArcFurnaceBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(3.5F, 6.0F)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> state.getValue(ArcFurnaceBlock.LIT) ? 13 : 0));

    /** Redstone-powered copper fence that shocks monsters. */
    public static final DeferredBlock<ShockFenceBlock> SHOCK_FENCE = BLOCKS.registerBlock("shock_fence", ShockFenceBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(2.5F, 6.0F)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .forceSolidOn());

    /** Forges storm traits into gear in the glow after a strike. */
    public static final DeferredBlock<StormAnvilBlock> STORM_ANVIL = BLOCKS.registerBlock("storm_anvil", StormAnvilBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(5.0F, 1200.0F)
                    .sound(SoundType.ANVIL)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()
                    .lightLevel(state -> state.getValue(StormAnvilBlock.GLOWING) ? 12 : 0));

    /** Sand blackened at the edge of a strike's fulgurite. Falls like sand. */
    public static final DeferredBlock<ColoredFallingBlock> SCORCHED_SAND = BLOCKS.registerBlock("scorched_sand",
            properties -> new ColoredFallingBlock(new ColorRGBA(0x7A6A4F), properties),
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_BROWN)
                    .instrument(NoteBlockInstrument.SNARE)
                    .strength(0.5F)
                    .sound(SoundType.SAND));

    /** Sandstone glazed in the Arc Furnace. */
    public static final DeferredBlock<Block> GLASSED_SANDSTONE = BLOCKS.registerBlock("glassed_sandstone", Block::new, glassedSandstone());

    public static final DeferredBlock<StairBlock> GLASSED_SANDSTONE_STAIRS = BLOCKS.registerBlock("glassed_sandstone_stairs",
            properties -> new StairBlock(GLASSED_SANDSTONE.get().defaultBlockState(), properties), glassedSandstone());

    public static final DeferredBlock<SlabBlock> GLASSED_SANDSTONE_SLAB = BLOCKS.registerBlock("glassed_sandstone_slab", SlabBlock::new,
            glassedSandstone());

    public static final DeferredBlock<WallBlock> GLASSED_SANDSTONE_WALL = BLOCKS.registerBlock("glassed_sandstone_wall", WallBlock::new,
            glassedSandstone().forceSolidOn());

    /** Reads the wind: points into it, gives a signal as strong as it, and a comparator reads its heading. */
    public static final DeferredBlock<WeatherVaneBlock> WEATHER_VANE = BLOCKS.registerBlock("weather_vane", WeatherVaneBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY));

    /** Slow, storm-free charge from the wind. */
    public static final DeferredBlock<AeolianTurbineBlock> AEOLIAN_TURBINE = BLOCKS.registerBlock("aeolian_turbine", AeolianTurbineBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(2.5F, 6.0F)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .noOcclusion());

    /** Leyden Jars set down as a block (up to four). It drops the jars themselves, so it has no item of its own. */
    public static final DeferredBlock<LeydenJarBlock> LEYDEN_JAR = BLOCKS.registerBlock("leyden_jar", LeydenJarBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_BLUE)
                    .strength(0.3F)
                    .sound(SoundType.GLASS)
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)
                    .lightLevel(state -> state.getValue(LeydenJarBlock.CHARGED) ? 4 : 0));

    /** A copper door that redstone electrifies instead of opening. */
    public static final DeferredBlock<ElectrifiedDoorBlock> ELECTRIFIED_COPPER_DOOR = BLOCKS.registerBlock("electrified_copper_door",
            ElectrifiedDoorBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(3.0F, 6.0F)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY));

    /** Gathers water from rain and dew. */
    public static final DeferredBlock<RainCondenserBlock> RAIN_CONDENSER = BLOCKS.registerBlock("rain_condenser", RainCondenserBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .noOcclusion());

    /** Spends a great deal of charge to change the weather. */
    public static final DeferredBlock<TempestEngineBlock> TEMPEST_ENGINE = BLOCKS.registerBlock("tempest_engine", TempestEngineBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .strength(5.0F, 1200.0F)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> 6));

    /** The trapdoor partner of the Electrified Copper Door. */
    public static final DeferredBlock<ElectrifiedTrapdoorBlock> ELECTRIFIED_COPPER_TRAPDOOR = BLOCKS.registerBlock("electrified_copper_trapdoor",
            ElectrifiedTrapdoorBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(3.0F, 6.0F)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()
                    .isValidSpawn(ModBlocks::neverSpawn));

    /** A belt that turns a walking creature's steps into charge. */
    public static final DeferredBlock<TreadmillBlock> TREADMILL = BLOCKS.registerBlock("treadmill", TreadmillBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(2.5F, 6.0F)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops());

    /** Dumps stored charge into nearby monsters on a redstone pulse. */
    public static final DeferredBlock<SparkGapBlock> SPARK_GAP = BLOCKS.registerBlock("spark_gap", SparkGapBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .noOcclusion());

    /** One end of a Bolt Network link: ride a bolt to its partner. */
    public static final DeferredBlock<BoltBeaconBlock> BOLT_BEACON = BLOCKS.registerBlock("bolt_beacon", BoltBeaconBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN)
                    .strength(5.0F, 1200.0F)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> 7));

    /** Light-blue fleece sheared from a Static Sheep: glows, and builds dry static twice as fast underfoot. */
    public static final DeferredBlock<Block> STATIC_WOOL = BLOCKS.registerBlock("static_wool", Block::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_BLUE)
                    .instrument(NoteBlockInstrument.GUITAR)
                    .strength(0.8F)
                    .sound(SoundType.WOOL)
                    .ignitedByLava()
                    .lightLevel(state -> 6));

    /** A Capacitor Bank around a Plasma Core: the Ionized tier of storage. */
    public static final DeferredBlock<IonizedCapacitorBlock> IONIZED_CAPACITOR = BLOCKS.registerBlock("ionized_capacitor",
            IonizedCapacitorBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PURPLE)
                    .strength(4.0F, 6.0F)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .lightLevel(state -> 3 + state.getValue(CapacitorBankBlock.LEVEL) * 3));

    /** Beams charge to a linked Tesla Receiver. */
    public static final DeferredBlock<TeslaTowerBlock> TESLA_TOWER = BLOCKS.registerBlock("tesla_tower", TeslaTowerBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(4.0F, 6.0F)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()
                    .lightLevel(state -> 5));

    /** Catches a Tesla Tower's beam. */
    public static final DeferredBlock<TeslaReceiverBlock> TESLA_RECEIVER = BLOCKS.registerBlock("tesla_receiver", TeslaReceiverBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(3.0F, 6.0F)
                    .sound(SoundType.COPPER)
                    .requiresCorrectToolForDrops()
                    .noOcclusion());

    // ------------------------------------------------------------------------------------------------ thunderstruck wood

    /** A trunk charred by lightning; its cracks still glow faintly. */
    public static final DeferredBlock<RotatedPillarBlock> THUNDERSTRUCK_LOG = BLOCKS.registerBlock("thunderstruck_log", RotatedPillarBlock::new,
            thunderstruckWood().lightLevel(state -> 3));

    public static final DeferredBlock<RotatedPillarBlock> THUNDERSTRUCK_WOOD = BLOCKS.registerBlock("thunderstruck_wood", RotatedPillarBlock::new,
            thunderstruckWood().lightLevel(state -> 3));

    public static final DeferredBlock<RotatedPillarBlock> STRIPPED_THUNDERSTRUCK_LOG = BLOCKS.registerBlock("stripped_thunderstruck_log",
            RotatedPillarBlock::new, thunderstruckWood());

    public static final DeferredBlock<RotatedPillarBlock> STRIPPED_THUNDERSTRUCK_WOOD = BLOCKS.registerBlock("stripped_thunderstruck_wood",
            RotatedPillarBlock::new, thunderstruckWood());

    public static final DeferredBlock<Block> THUNDERSTRUCK_PLANKS = BLOCKS.registerBlock("thunderstruck_planks", Block::new,
            thunderstruckWood().strength(2.0F, 3.0F));

    public static final DeferredBlock<StairBlock> THUNDERSTRUCK_STAIRS = BLOCKS.registerBlock("thunderstruck_stairs",
            properties -> new StairBlock(THUNDERSTRUCK_PLANKS.get().defaultBlockState(), properties), thunderstruckWood().strength(2.0F, 3.0F));

    public static final DeferredBlock<SlabBlock> THUNDERSTRUCK_SLAB = BLOCKS.registerBlock("thunderstruck_slab", SlabBlock::new,
            thunderstruckWood().strength(2.0F, 3.0F));

    public static final DeferredBlock<FenceBlock> THUNDERSTRUCK_FENCE = BLOCKS.registerBlock("thunderstruck_fence", FenceBlock::new,
            thunderstruckWood().strength(2.0F, 3.0F).forceSolidOn());

    public static final DeferredBlock<FenceGateBlock> THUNDERSTRUCK_FENCE_GATE = BLOCKS.registerBlock("thunderstruck_fence_gate",
            properties -> new FenceGateBlock(ModWoodTypes.THUNDERSTRUCK, properties), thunderstruckWood().strength(2.0F, 3.0F).forceSolidOn());

    public static final DeferredBlock<DoorBlock> THUNDERSTRUCK_DOOR = BLOCKS.registerBlock("thunderstruck_door",
            properties -> new DoorBlock(ModWoodTypes.THUNDERSTRUCK_SET, properties),
            thunderstruckWood().strength(3.0F).noOcclusion().pushReaction(PushReaction.DESTROY));

    public static final DeferredBlock<TrapDoorBlock> THUNDERSTRUCK_TRAPDOOR = BLOCKS.registerBlock("thunderstruck_trapdoor",
            properties -> new TrapDoorBlock(ModWoodTypes.THUNDERSTRUCK_SET, properties),
            thunderstruckWood().strength(3.0F).noOcclusion().isValidSpawn(ModBlocks::neverSpawn));

    public static final DeferredBlock<ButtonBlock> THUNDERSTRUCK_BUTTON = BLOCKS.registerBlock("thunderstruck_button",
            properties -> new ButtonBlock(ModWoodTypes.THUNDERSTRUCK_SET, 30, properties),
            BlockBehaviour.Properties.of().noCollission().strength(0.5F).pushReaction(PushReaction.DESTROY));

    public static final DeferredBlock<PressurePlateBlock> THUNDERSTRUCK_PRESSURE_PLATE = BLOCKS.registerBlock("thunderstruck_pressure_plate",
            properties -> new PressurePlateBlock(ModWoodTypes.THUNDERSTRUCK_SET, properties),
            thunderstruckWood().forceSolidOn().noCollission().strength(0.5F).pushReaction(PushReaction.DESTROY));

    // ------------------------------------------------------------------------------------------------ storm effects

    /** Grass burnt in a Lichtenberg pattern by a strike. Natural marks heal back into grass; hand-placed ones stay. */
    public static final DeferredBlock<ScorchedGrassBlock> SCORCHED_GRASS = BLOCKS.registerBlock("scorched_grass", ScorchedGrassBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BROWN)
                    .randomTicks()
                    .strength(0.6F)
                    .sound(SoundType.GRASS));

    /** Stone burnt in a Lichtenberg pattern by a strike. Natural marks weather back into stone; hand-placed ones stay. */
    public static final DeferredBlock<ScorchedStoneBlock> SCORCHED_STONE = BLOCKS.registerBlock("scorched_stone", ScorchedStoneBlock::new,
            BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .instrument(NoteBlockInstrument.BASEDRUM)
                    .randomTicks()
                    .requiresCorrectToolForDrops()
                    .strength(1.5F, 6.0F));

    /**
     * A water cauldron charged by natural lightning. Its charge leaks away, so it ticks randomly. A full copy of the
     * cauldron's properties, drops included: it breaks into a plain cauldron.
     */
    public static final DeferredBlock<ElectrifiedCauldronBlock> ELECTRIFIED_CAULDRON = BLOCKS.registerBlock("electrified_cauldron",
            ElectrifiedCauldronBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.CAULDRON)
                    .randomTicks()
                    .lightLevel(state -> 4));

    /** Nitrogen-rich farmland left by a strike. A full copy of farmland, drops included (dirt). */
    public static final DeferredBlock<StormTilledSoilBlock> STORM_TILLED_SOIL = BLOCKS.registerBlock("storm_tilled_soil",
            StormTilledSoilBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.FARMLAND));

    /** A fresh properties object for every block of the polished fulgurite family (they cannot be shared). */
    private static BlockBehaviour.Properties polishedFulgurite() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_CYAN)
                .instrument(NoteBlockInstrument.HAT)
                .strength(2.0F, 6.0F)
                .sound(SoundType.AMETHYST)
                .requiresCorrectToolForDrops();
    }

    private static BlockBehaviour.Properties glassedSandstone() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.SAND)
                .instrument(NoteBlockInstrument.BASEDRUM)
                .strength(1.2F, 6.0F)
                .sound(SoundType.STONE)
                .requiresCorrectToolForDrops();
    }

    /** Charcoal-black wood, otherwise like oak. */
    private static BlockBehaviour.Properties thunderstruckWood() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_BLACK)
                .instrument(NoteBlockInstrument.BASS)
                .strength(2.0F)
                .sound(SoundType.WOOD)
                .ignitedByLava();
    }

    private static BlockBehaviour.Properties fulguriteGlass() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_LIGHT_GRAY)
                .instrument(NoteBlockInstrument.HAT)
                .strength(0.3F)
                .sound(SoundType.GLASS)
                .noOcclusion();
    }

    private static int flickerLight(BlockState state) {
        return state.getValue(FulguriteGlassBlock.FLICKER) ? FulguriteGlassBlock.FLICKER_LIGHT : 0;
    }

    private static boolean never(BlockState state, BlockGetter level, BlockPos pos) {
        return false;
    }

    private static Boolean neverSpawn(BlockState state, BlockGetter level, BlockPos pos, EntityType<?> entityType) {
        return false;
    }

    private ModBlocks() {
    }
}
