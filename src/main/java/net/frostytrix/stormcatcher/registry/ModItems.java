package net.frostytrix.stormcatcher.registry;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.item.BallLightningJarItem;
import net.frostytrix.stormcatcher.item.BottledLightningItem;
import net.frostytrix.stormcatcher.item.CloudInABottleItem;
import net.frostytrix.stormcatcher.item.ConductiveArrowItem;
import net.frostytrix.stormcatcher.item.ConductorArmorItem;
import net.frostytrix.stormcatcher.item.ConductorChestplateItem;
import net.frostytrix.stormcatcher.item.ElectromagnetItem;
import net.frostytrix.stormcatcher.item.FulgurLanceItem;
import net.frostytrix.stormcatcher.item.GalvanicPickaxeItem;
import net.frostytrix.stormcatcher.item.HailstoneItem;
import net.frostytrix.stormcatcher.item.LeydenJarItem;
import net.frostytrix.stormcatcher.item.MagnetBootsItem;
import net.frostytrix.stormcatcher.item.RaincloudCrownItem;
import net.frostytrix.stormcatcher.item.StaticGlovesItem;
import net.frostytrix.stormcatcher.item.StormChartItem;
import net.frostytrix.stormcatcher.item.StormKiteItem;
import net.frostytrix.stormcatcher.item.StormShieldItem;
import net.frostytrix.stormcatcher.item.StormTomeItem;
import net.frostytrix.stormcatcher.item.StormcallerHammerItem;
import net.frostytrix.stormcatcher.item.StormglassSpyglassItem;
import net.frostytrix.stormcatcher.item.StrikeCompassItem;
import net.frostytrix.stormcatcher.item.TempestMaulItem;
import net.frostytrix.stormcatcher.item.TeslaGauntletItem;
import net.frostytrix.stormcatcher.item.ThunderChargeItem;
import net.frostytrix.stormcatcher.item.TuningForkItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BannerPatternItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SmithingTemplateItem;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Stormcatcher.MOD_ID);

    public static final DeferredItem<Item> FULGURITE_SHARD = ITEMS.registerSimpleItem("fulgurite_shard");

    public static final DeferredItem<Item> STATIC_ESSENCE = ITEMS.registerSimpleItem("static_essence",
            new Item.Properties().rarity(Rarity.UNCOMMON));

    public static final DeferredItem<BottledLightningItem> BOTTLED_LIGHTNING = ITEMS.registerItem("bottled_lightning",
            BottledLightningItem::new, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));

    public static final DeferredItem<StormcallerHammerItem> STORMCALLER_HAMMER = ITEMS.registerItem("stormcaller_hammer",
            StormcallerHammerItem::new, StormcallerHammerItem.createProperties());

    /** Copper that caught a lightning bolt (a lightning transmutation). The glint marks the trapped charge. */
    public static final DeferredItem<Item> CHARGED_COPPER_INGOT = ITEMS.registerSimpleItem("charged_copper_ingot",
            new Item.Properties().component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true));

    public static final DeferredItem<LeydenJarItem> LEYDEN_JAR = ITEMS.registerItem("leyden_jar",
            LeydenJarItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));

    public static final DeferredItem<StormKiteItem> STORM_KITE = ITEMS.registerItem("storm_kite",
            StormKiteItem::new, new Item.Properties().durability(24));

    public static final DeferredItem<DeferredSpawnEggItem> STORM_WISP_SPAWN_EGG = ITEMS.registerItem("storm_wisp_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.STORM_WISP, 0x1F2B4D, 0x8FE3FF, properties));

    public static final DeferredItem<BlockItem> FULGURITE = ITEMS.registerSimpleBlockItem("fulgurite", ModBlocks.FULGURITE);

    public static final DeferredItem<BlockItem> POLISHED_FULGURITE = ITEMS.registerSimpleBlockItem("polished_fulgurite",
            ModBlocks.POLISHED_FULGURITE);

    public static final DeferredItem<BlockItem> STORM_COLLECTOR = ITEMS.registerSimpleBlockItem("storm_collector",
            ModBlocks.STORM_COLLECTOR, new Item.Properties().rarity(Rarity.UNCOMMON));

    public static final DeferredItem<BlockItem> STORM_BAROMETER = ITEMS.registerSimpleBlockItem("storm_barometer",
            ModBlocks.STORM_BAROMETER);

    public static final DeferredItem<BlockItem> GROUNDING_ROD = ITEMS.registerSimpleBlockItem("grounding_rod", ModBlocks.GROUNDING_ROD);

    public static final DeferredItem<BlockItem> LIGHTNING_DETECTOR = ITEMS.registerSimpleBlockItem("lightning_detector",
            ModBlocks.LIGHTNING_DETECTOR);

    public static final DeferredItem<BlockItem> BUDDING_FULGURITE = ITEMS.registerSimpleBlockItem("budding_fulgurite",
            ModBlocks.BUDDING_FULGURITE);

    public static final DeferredItem<BlockItem> FULGURITE_BUD = ITEMS.registerSimpleBlockItem("fulgurite_bud", ModBlocks.FULGURITE_BUD);

    public static final DeferredItem<BlockItem> FULGURITE_CLUSTER = ITEMS.registerSimpleBlockItem("fulgurite_cluster",
            ModBlocks.FULGURITE_CLUSTER);

    public static final DeferredItem<DeferredSpawnEggItem> SPARK_SPAWN_EGG = ITEMS.registerItem("spark_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.SPARK, 0xFFE45C, 0xFFFFFF, properties));

    public static final DeferredItem<DeferredSpawnEggItem> BALL_LIGHTNING_SPAWN_EGG = ITEMS.registerItem("ball_lightning_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.BALL_LIGHTNING, 0x9FF3FF, 0xFFFFFF, properties));

    public static final DeferredItem<BlockItem> POLISHED_FULGURITE_STAIRS = ITEMS.registerSimpleBlockItem("polished_fulgurite_stairs", ModBlocks.POLISHED_FULGURITE_STAIRS);

    public static final DeferredItem<BlockItem> POLISHED_FULGURITE_SLAB = ITEMS.registerSimpleBlockItem("polished_fulgurite_slab", ModBlocks.POLISHED_FULGURITE_SLAB);

    public static final DeferredItem<BlockItem> POLISHED_FULGURITE_WALL = ITEMS.registerSimpleBlockItem("polished_fulgurite_wall", ModBlocks.POLISHED_FULGURITE_WALL);

    public static final DeferredItem<BlockItem> FULGURITE_BRICKS = ITEMS.registerSimpleBlockItem("fulgurite_bricks", ModBlocks.FULGURITE_BRICKS);

    public static final DeferredItem<BlockItem> FULGURITE_BRICK_STAIRS = ITEMS.registerSimpleBlockItem("fulgurite_brick_stairs", ModBlocks.FULGURITE_BRICK_STAIRS);

    public static final DeferredItem<BlockItem> FULGURITE_BRICK_SLAB = ITEMS.registerSimpleBlockItem("fulgurite_brick_slab", ModBlocks.FULGURITE_BRICK_SLAB);

    public static final DeferredItem<BlockItem> FULGURITE_BRICK_WALL = ITEMS.registerSimpleBlockItem("fulgurite_brick_wall", ModBlocks.FULGURITE_BRICK_WALL);

    public static final DeferredItem<BlockItem> CHISELED_FULGURITE = ITEMS.registerSimpleBlockItem("chiseled_fulgurite", ModBlocks.CHISELED_FULGURITE);

    public static final DeferredItem<BlockItem> FULGURITE_GLASS = ITEMS.registerSimpleBlockItem("fulgurite_glass", ModBlocks.FULGURITE_GLASS);

    public static final DeferredItem<BlockItem> FULGURITE_GLASS_PANE = ITEMS.registerSimpleBlockItem("fulgurite_glass_pane", ModBlocks.FULGURITE_GLASS_PANE);

    public static final DeferredItem<BlockItem> SCORCHED_GRASS = ITEMS.registerSimpleBlockItem("scorched_grass", ModBlocks.SCORCHED_GRASS);

    public static final DeferredItem<BlockItem> ARC_LAMP = ITEMS.registerSimpleBlockItem("arc_lamp", ModBlocks.ARC_LAMP);

    public static final DeferredItem<StrikeCompassItem> STRIKE_COMPASS = ITEMS.registerItem("strike_compass",
            StrikeCompassItem::new, new Item.Properties().stacksTo(1));

    public static final DeferredItem<CloudInABottleItem> CLOUD_IN_A_BOTTLE = ITEMS.registerItem("cloud_in_a_bottle",
            CloudInABottleItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON).craftRemainder(Items.GLASS_BOTTLE));

    public static final DeferredItem<BannerPatternItem> THUNDERBOLT_BANNER_PATTERN = ITEMS.registerItem("thunderbolt_banner_pattern",
            properties -> new BannerPatternItem(ModTags.THUNDERBOLT_PATTERN_ITEM, properties),
            new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));

    public static final DeferredItem<HailstoneItem> HAILSTONE = ITEMS.registerItem("hailstone", HailstoneItem::new,
            new Item.Properties().stacksTo(16));

    public static final DeferredItem<ThunderChargeItem> THUNDER_CHARGE = ITEMS.registerItem("thunder_charge", ThunderChargeItem::new,
            new Item.Properties().rarity(Rarity.UNCOMMON));

    public static final DeferredItem<BlockItem> TESLA_COIL = ITEMS.registerSimpleBlockItem("tesla_coil", ModBlocks.TESLA_COIL,
            new Item.Properties().rarity(Rarity.UNCOMMON));

    public static final DeferredItem<BlockItem> NIMBUS = ITEMS.registerSimpleBlockItem("nimbus", ModBlocks.NIMBUS);

    public static final DeferredItem<BlockItem> STORM_TILLED_SOIL = ITEMS.registerSimpleBlockItem("storm_tilled_soil", ModBlocks.STORM_TILLED_SOIL);

    public static final DeferredItem<DeferredSpawnEggItem> ARC_WRAITH_SPAWN_EGG = ITEMS.registerItem("arc_wraith_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.ARC_WRAITH, 0x2A1B4D, 0xC9A6FF, properties));

    public static final DeferredItem<BlockItem> CAPACITOR_BANK = ITEMS.registerSimpleBlockItem("capacitor_bank", ModBlocks.CAPACITOR_BANK);

    public static final DeferredItem<BlockItem> VAN_DE_GRAAFF_GENERATOR = ITEMS.registerSimpleBlockItem("van_de_graaff_generator",
            ModBlocks.VAN_DE_GRAAFF_GENERATOR);

    public static final DeferredItem<ElectromagnetItem> ELECTROMAGNET = ITEMS.registerItem("electromagnet", ElectromagnetItem::new,
            new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));

    public static final DeferredItem<GalvanicPickaxeItem> GALVANIC_PICKAXE = ITEMS.registerItem("galvanic_pickaxe", GalvanicPickaxeItem::new,
            GalvanicPickaxeItem.createProperties());

    public static final DeferredItem<BallLightningJarItem> BALL_LIGHTNING_JAR = ITEMS.registerItem("ball_lightning_jar",
            BallLightningJarItem::new, new Item.Properties().stacksTo(16).rarity(Rarity.RARE));

    public static final DeferredItem<DeferredSpawnEggItem> THUNDERHEAD_SPAWN_EGG = ITEMS.registerItem("thunderhead_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.THUNDERHEAD, 0x4A5160, 0xFFE45C, properties));

    public static final DeferredItem<BlockItem> FULGURITE_LENS = ITEMS.registerSimpleBlockItem("fulgurite_lens", ModBlocks.FULGURITE_LENS);

    public static final DeferredItem<BlockItem> ELECTRO_FISHING_SNARE = ITEMS.registerSimpleBlockItem("electro_fishing_snare",
            ModBlocks.ELECTRO_FISHING_SNARE);

    public static final DeferredItem<BlockItem> PLASMA_GLOBE = ITEMS.registerSimpleBlockItem("plasma_globe", ModBlocks.PLASMA_GLOBE);

    public static final DeferredItem<BlockItem> STORM_TRANSFORMER = ITEMS.registerSimpleBlockItem("storm_transformer", ModBlocks.STORM_TRANSFORMER);

    public static final DeferredItem<ConductorArmorItem> CONDUCTOR_HELMET = ITEMS.registerItem("conductor_helmet",
            properties -> new ConductorArmorItem(ArmorItem.Type.HELMET, properties));

    public static final DeferredItem<ConductorChestplateItem> CONDUCTOR_CHESTPLATE = ITEMS.registerItem("conductor_chestplate",
            ConductorChestplateItem::new);

    public static final DeferredItem<ConductorArmorItem> CONDUCTOR_LEGGINGS = ITEMS.registerItem("conductor_leggings",
            properties -> new ConductorArmorItem(ArmorItem.Type.LEGGINGS, properties));

    public static final DeferredItem<ConductorArmorItem> CONDUCTOR_BOOTS = ITEMS.registerItem("conductor_boots",
            properties -> new ConductorArmorItem(ArmorItem.Type.BOOTS, properties));

    public static final DeferredItem<TeslaGauntletItem> TESLA_GAUNTLET = ITEMS.registerItem("tesla_gauntlet", TeslaGauntletItem::new,
            new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));

    public static final DeferredItem<DeferredSpawnEggItem> STATIC_MITE_SPAWN_EGG = ITEMS.registerItem("static_mite_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.STATIC_MITE, 0x3A4E5A, 0x7FE9FF, properties));

    public static final DeferredItem<DeferredSpawnEggItem> GLASSCRAB_SPAWN_EGG = ITEMS.registerItem("glasscrab_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.GLASSCRAB, 0xD2C08A, 0x5F8494, properties));

    public static final DeferredItem<BlockItem> THUNDERSTRUCK_LOG = ITEMS.registerSimpleBlockItem("thunderstruck_log", ModBlocks.THUNDERSTRUCK_LOG);
    public static final DeferredItem<BlockItem> THUNDERSTRUCK_WOOD = ITEMS.registerSimpleBlockItem("thunderstruck_wood", ModBlocks.THUNDERSTRUCK_WOOD);
    public static final DeferredItem<BlockItem> STRIPPED_THUNDERSTRUCK_LOG = ITEMS.registerSimpleBlockItem("stripped_thunderstruck_log",
            ModBlocks.STRIPPED_THUNDERSTRUCK_LOG);
    public static final DeferredItem<BlockItem> STRIPPED_THUNDERSTRUCK_WOOD = ITEMS.registerSimpleBlockItem("stripped_thunderstruck_wood",
            ModBlocks.STRIPPED_THUNDERSTRUCK_WOOD);
    public static final DeferredItem<BlockItem> THUNDERSTRUCK_PLANKS = ITEMS.registerSimpleBlockItem("thunderstruck_planks", ModBlocks.THUNDERSTRUCK_PLANKS);
    public static final DeferredItem<BlockItem> THUNDERSTRUCK_STAIRS = ITEMS.registerSimpleBlockItem("thunderstruck_stairs", ModBlocks.THUNDERSTRUCK_STAIRS);
    public static final DeferredItem<BlockItem> THUNDERSTRUCK_SLAB = ITEMS.registerSimpleBlockItem("thunderstruck_slab", ModBlocks.THUNDERSTRUCK_SLAB);
    public static final DeferredItem<BlockItem> THUNDERSTRUCK_FENCE = ITEMS.registerSimpleBlockItem("thunderstruck_fence", ModBlocks.THUNDERSTRUCK_FENCE);
    public static final DeferredItem<BlockItem> THUNDERSTRUCK_FENCE_GATE = ITEMS.registerSimpleBlockItem("thunderstruck_fence_gate",
            ModBlocks.THUNDERSTRUCK_FENCE_GATE);
    public static final DeferredItem<DoubleHighBlockItem> THUNDERSTRUCK_DOOR = ITEMS.registerItem("thunderstruck_door",
            properties -> new DoubleHighBlockItem(ModBlocks.THUNDERSTRUCK_DOOR.get(), properties));
    public static final DeferredItem<BlockItem> THUNDERSTRUCK_TRAPDOOR = ITEMS.registerSimpleBlockItem("thunderstruck_trapdoor",
            ModBlocks.THUNDERSTRUCK_TRAPDOOR);
    public static final DeferredItem<BlockItem> THUNDERSTRUCK_BUTTON = ITEMS.registerSimpleBlockItem("thunderstruck_button", ModBlocks.THUNDERSTRUCK_BUTTON);
    public static final DeferredItem<BlockItem> THUNDERSTRUCK_PRESSURE_PLATE = ITEMS.registerSimpleBlockItem("thunderstruck_pressure_plate",
            ModBlocks.THUNDERSTRUCK_PRESSURE_PLATE);

    public static final DeferredItem<BlockItem> COPPER_CABLE = ITEMS.registerSimpleBlockItem("copper_cable", ModBlocks.COPPER_CABLE);
    public static final DeferredItem<BlockItem> ARC_FURNACE = ITEMS.registerSimpleBlockItem("arc_furnace", ModBlocks.ARC_FURNACE);
    public static final DeferredItem<BlockItem> SHOCK_FENCE = ITEMS.registerSimpleBlockItem("shock_fence", ModBlocks.SHOCK_FENCE);
    public static final DeferredItem<BlockItem> STORM_ANVIL = ITEMS.registerSimpleBlockItem("storm_anvil", ModBlocks.STORM_ANVIL,
            new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<BlockItem> SCORCHED_SAND = ITEMS.registerSimpleBlockItem("scorched_sand", ModBlocks.SCORCHED_SAND);
    public static final DeferredItem<BlockItem> GLASSED_SANDSTONE = ITEMS.registerSimpleBlockItem("glassed_sandstone", ModBlocks.GLASSED_SANDSTONE);
    public static final DeferredItem<BlockItem> GLASSED_SANDSTONE_STAIRS = ITEMS.registerSimpleBlockItem("glassed_sandstone_stairs",
            ModBlocks.GLASSED_SANDSTONE_STAIRS);
    public static final DeferredItem<BlockItem> GLASSED_SANDSTONE_SLAB = ITEMS.registerSimpleBlockItem("glassed_sandstone_slab",
            ModBlocks.GLASSED_SANDSTONE_SLAB);
    public static final DeferredItem<BlockItem> GLASSED_SANDSTONE_WALL = ITEMS.registerSimpleBlockItem("glassed_sandstone_wall",
            ModBlocks.GLASSED_SANDSTONE_WALL);

    public static final DeferredItem<ConductiveArrowItem> CONDUCTIVE_ARROW = ITEMS.registerItem("conductive_arrow", ConductiveArrowItem::new);

    public static final DeferredItem<MobBucketItem> ARC_EEL_BUCKET = ITEMS.registerItem("arc_eel_bucket",
            properties -> new MobBucketItem(ModEntities.ARC_EEL.get(), Fluids.WATER, SoundEvents.BUCKET_EMPTY_FISH, properties),
            new Item.Properties().stacksTo(1));

    public static final DeferredItem<DeferredSpawnEggItem> ARC_EEL_SPAWN_EGG = ITEMS.registerItem("arc_eel_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.ARC_EEL, 0x1F3550, 0x9FF3FF, properties));

    public static final DeferredItem<TempestMaulItem> TEMPEST_MAUL = ITEMS.registerItem("tempest_maul", TempestMaulItem::new,
            TempestMaulItem.createMaulProperties());

    /** Dropped only by Arc Wraiths slain during a Tempest: the smithing template for the Tempest Maul. */
    public static final DeferredItem<Item> TEMPEST_CORE = ITEMS.registerSimpleItem("tempest_core",
            new Item.Properties().rarity(Rarity.EPIC).fireResistant().component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true));

    public static final DeferredItem<RaincloudCrownItem> RAINCLOUD_CROWN = ITEMS.registerItem("raincloud_crown", RaincloudCrownItem::new,
            new Item.Properties().stacksTo(1).rarity(Rarity.RARE));

    public static final DeferredItem<BlockItem> FULGURITE_TILES = ITEMS.registerSimpleBlockItem("fulgurite_tiles", ModBlocks.FULGURITE_TILES);
    public static final DeferredItem<BlockItem> FULGURITE_TILE_STAIRS = ITEMS.registerSimpleBlockItem("fulgurite_tile_stairs",
            ModBlocks.FULGURITE_TILE_STAIRS);
    public static final DeferredItem<BlockItem> FULGURITE_TILE_SLAB = ITEMS.registerSimpleBlockItem("fulgurite_tile_slab",
            ModBlocks.FULGURITE_TILE_SLAB);
    public static final DeferredItem<BlockItem> FULGURITE_TILE_WALL = ITEMS.registerSimpleBlockItem("fulgurite_tile_wall",
            ModBlocks.FULGURITE_TILE_WALL);
    public static final DeferredItem<BlockItem> FULGURITE_PILLAR = ITEMS.registerSimpleBlockItem("fulgurite_pillar", ModBlocks.FULGURITE_PILLAR);
    public static final DeferredItem<BlockItem> SCORCHED_STONE = ITEMS.registerSimpleBlockItem("scorched_stone", ModBlocks.SCORCHED_STONE);
    public static final DeferredItem<BlockItem> WEATHER_VANE = ITEMS.registerSimpleBlockItem("weather_vane", ModBlocks.WEATHER_VANE);
    public static final DeferredItem<BlockItem> AEOLIAN_TURBINE = ITEMS.registerSimpleBlockItem("aeolian_turbine", ModBlocks.AEOLIAN_TURBINE);
    public static final DeferredItem<DoubleHighBlockItem> ELECTRIFIED_COPPER_DOOR = ITEMS.registerItem("electrified_copper_door",
            properties -> new DoubleHighBlockItem(ModBlocks.ELECTRIFIED_COPPER_DOOR.get(), properties));
    public static final DeferredItem<BlockItem> RAIN_CONDENSER = ITEMS.registerSimpleBlockItem("rain_condenser", ModBlocks.RAIN_CONDENSER);
    public static final DeferredItem<BlockItem> TEMPEST_ENGINE = ITEMS.registerSimpleBlockItem("tempest_engine", ModBlocks.TEMPEST_ENGINE,
            new Item.Properties().rarity(Rarity.EPIC));

    public static final DeferredItem<FulgurLanceItem> FULGUR_LANCE = ITEMS.registerItem("fulgur_lance", FulgurLanceItem::new,
            FulgurLanceItem.createProperties());

    public static final DeferredItem<StormShieldItem> STORM_SHIELD = ITEMS.registerItem("storm_shield", StormShieldItem::new,
            new Item.Properties().durability(504).rarity(Rarity.UNCOMMON));

    /** Lodestone-dark iron that a lightning strike magnetized (a lightning transmutation of an iron ingot). */
    public static final DeferredItem<Item> MAGNETITE = ITEMS.registerSimpleItem("magnetite");

    public static final DeferredItem<MagnetBootsItem> MAGNET_BOOTS = ITEMS.registerItem("magnet_boots", MagnetBootsItem::new,
            new Item.Properties().durability(ArmorItem.Type.BOOTS.getDurability(15)));

    public static final DeferredItem<ArmorItem> GROUNDING_BOOTS = ITEMS.registerItem("grounding_boots",
            properties -> new ArmorItem(ModArmorMaterials.GROUNDING, ArmorItem.Type.BOOTS, properties),
            new Item.Properties().durability(ArmorItem.Type.BOOTS.getDurability(13)));

    public static final DeferredItem<StormglassSpyglassItem> STORMGLASS_SPYGLASS = ITEMS.registerItem("stormglass_spyglass",
            StormglassSpyglassItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON));

    public static final DeferredItem<StaticGlovesItem> STATIC_GLOVES = ITEMS.registerItem("static_gloves", StaticGlovesItem::new,
            new Item.Properties().stacksTo(1));

    /** Smithing template for the Storm armour trim; dropped by Arc Wraiths now and then. */
    public static final DeferredItem<SmithingTemplateItem> STORM_ARMOR_TRIM_SMITHING_TEMPLATE = ITEMS.register(
            "storm_armor_trim_smithing_template", () -> SmithingTemplateItem.createArmorTrimTemplate(Stormcatcher.id("storm")));

    public static final DeferredItem<BlockItem> ELECTRIFIED_COPPER_TRAPDOOR = ITEMS.registerSimpleBlockItem("electrified_copper_trapdoor",
            ModBlocks.ELECTRIFIED_COPPER_TRAPDOOR);
    public static final DeferredItem<BlockItem> TREADMILL = ITEMS.registerSimpleBlockItem("treadmill", ModBlocks.TREADMILL);
    public static final DeferredItem<BlockItem> SPARK_GAP = ITEMS.registerSimpleBlockItem("spark_gap", ModBlocks.SPARK_GAP);
    public static final DeferredItem<BlockItem> BOLT_BEACON = ITEMS.registerSimpleBlockItem("bolt_beacon", ModBlocks.BOLT_BEACON,
            new Item.Properties().rarity(Rarity.RARE));

    /** Iron coated in the Arc Furnace (arc smelting only). Gear galvanized with it stops drawing lightning. */
    public static final DeferredItem<Item> GALVANIZED_IRON_INGOT = ITEMS.registerSimpleItem("galvanized_iron_ingot");

    /** A book bound with Static Essence, waiting for natural lightning to make it a Storm Tome. */
    public static final DeferredItem<Item> STATIC_TOME = ITEMS.registerSimpleItem("static_tome", new Item.Properties().stacksTo(16));

    public static final DeferredItem<StormTomeItem> STORM_TOME = ITEMS.registerItem("storm_tome", StormTomeItem::new,
            new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));

    public static final DeferredItem<TuningForkItem> TUNING_FORK = ITEMS.registerItem("tuning_fork", TuningForkItem::new,
            new Item.Properties().stacksTo(1));

    public static final DeferredItem<BlockItem> STATIC_WOOL = ITEMS.registerSimpleBlockItem("static_wool", ModBlocks.STATIC_WOOL);
    public static final DeferredItem<BlockItem> IONIZED_CAPACITOR = ITEMS.registerSimpleBlockItem("ionized_capacitor", ModBlocks.IONIZED_CAPACITOR,
            new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<BlockItem> TESLA_TOWER = ITEMS.registerSimpleBlockItem("tesla_tower", ModBlocks.TESLA_TOWER,
            new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<BlockItem> TESLA_RECEIVER = ITEMS.registerSimpleBlockItem("tesla_receiver", ModBlocks.TESLA_RECEIVER);

    /** Ball lightning a Supercell's natural lightning fused in its jar: the heart of the Ionized tier. */
    public static final DeferredItem<Item> PLASMA_CORE = ITEMS.registerSimpleItem("plasma_core",
            new Item.Properties().rarity(Rarity.RARE).component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true));

    public static final DeferredItem<StormChartItem> STORM_CHART = ITEMS.registerItem("storm_chart", StormChartItem::new,
            new Item.Properties().stacksTo(1));

    public static final DeferredItem<DeferredSpawnEggItem> TEMPEST_ELEMENTAL_SPAWN_EGG = ITEMS.registerItem("tempest_elemental_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.TEMPEST_ELEMENTAL, 0x1A0F33, 0xE0C8FF, properties));

    public static final DeferredItem<DeferredSpawnEggItem> CLOUD_WHALE_SPAWN_EGG = ITEMS.registerItem("cloud_whale_spawn_egg",
            properties -> new DeferredSpawnEggItem(ModEntities.CLOUD_WHALE, 0xF4F6FA, 0x9AA6B8, properties));

    private ModItems() {
    }
}
