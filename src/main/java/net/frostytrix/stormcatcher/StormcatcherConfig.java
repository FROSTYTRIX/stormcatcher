package net.frostytrix.stormcatcher;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Per-world gameplay settings ({@code serverconfig/stormcatcher-server.toml}), synced to clients on join.
 * Values are only read at runtime inside a loaded world, never during registration.
 */
public final class StormcatcherConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.IntValue COLLECTOR_CAPACITY;
    public static final ModConfigSpec.IntValue COLLECTOR_STRIKE_CHANCE;
    public static final ModConfigSpec.IntValue COLLECTOR_CHARGE_PER_STRIKE;
    public static final ModConfigSpec.IntValue COLLECTOR_RAIN_CHANCE;
    public static final ModConfigSpec.IntValue COLLECTOR_STRIKE_RADIUS;

    public static final ModConfigSpec.DoubleValue TRANSMUTATION_RADIUS;
    public static final ModConfigSpec.IntValue TRANSMUTATION_LIMIT;

    public static final ModConfigSpec.IntValue KITE_STRIKE_CHANCE;
    public static final ModConfigSpec.IntValue KITE_CHARGE_PER_STRIKE;
    public static final ModConfigSpec.BooleanValue KITE_SEEDS_STORMS;
    public static final ModConfigSpec.IntValue KITE_SEED_SECONDS;

    public static final ModConfigSpec.IntValue FULGURITE_RADIUS;
    public static final ModConfigSpec.DoubleValue FULGURITE_CHANCE;

    public static final ModConfigSpec.DoubleValue HAMMER_ARC_DAMAGE;
    public static final ModConfigSpec.DoubleValue HAMMER_ARC_RANGE;
    public static final ModConfigSpec.IntValue HAMMER_ARC_JUMPS;
    public static final ModConfigSpec.DoubleValue HAMMER_OVERLOAD_MULTIPLIER;
    public static final ModConfigSpec.IntValue HAMMER_CALL_RANGE;
    public static final ModConfigSpec.IntValue HAMMER_STORM_CHARGE_CHANCE;

    public static final ModConfigSpec.BooleanValue WISPS_FADE_AFTER_STORM;

    public static final ModConfigSpec.DoubleValue STATIC_OVERLOAD_DAMAGE;

    public static final ModConfigSpec.DoubleValue THUNDERSTORM_CHANCE;
    public static final ModConfigSpec.DoubleValue CLEAR_WEATHER_SCALE;
    public static final ModConfigSpec.BooleanValue EARLY_FIRST_STORM;
    public static final ModConfigSpec.BooleanValue DRY_STORMS;
    public static final ModConfigSpec.BooleanValue CONDUCTIVE_TARGETING;
    public static final ModConfigSpec.IntValue CONDUCTIVE_STRIKE_CHANCE;
    public static final ModConfigSpec.DoubleValue BALL_LIGHTNING_CHANCE;

    public static final ModConfigSpec.IntValue GEODE_RADIUS;
    public static final ModConfigSpec.IntValue GEODE_GROWTH_PER_STRIKE;
    public static final ModConfigSpec.IntValue CROP_RADIUS;
    public static final ModConfigSpec.DoubleValue CROP_GROWTH_CHANCE;
    public static final ModConfigSpec.BooleanValue SCORCH_MARKS;
    public static final ModConfigSpec.IntValue ARC_LAMP_BURN_TICKS;
    public static final ModConfigSpec.IntValue ARC_LAMP_RADIUS;

    public static final ModConfigSpec.IntValue GROUNDING_RADIUS;
    public static final ModConfigSpec.DoubleValue STATIC_DRAIN_RADIUS;

    public static final ModConfigSpec.IntValue DETECTOR_RANGE;

    public static final ModConfigSpec.DoubleValue TESLA_RANGE;
    public static final ModConfigSpec.DoubleValue TESLA_DAMAGE;
    public static final ModConfigSpec.IntValue TESLA_INTERVAL;
    public static final ModConfigSpec.BooleanValue HAIL;
    public static final ModConfigSpec.DoubleValue HAIL_PER_SECOND;
    public static final ModConfigSpec.BooleanValue SPOOKED_HORSES;
    public static final ModConfigSpec.BooleanValue GROUNDED_PHANTOMS;
    public static final ModConfigSpec.IntValue LICHTENBERG_COOLDOWN;
    public static final ModConfigSpec.IntValue GENERATOR_CRANKS_PER_CHARGE;
    public static final ModConfigSpec.BooleanValue FORESHADOWING;
    public static final ModConfigSpec.IntValue TRANSFORMER_FE_PER_CHARGE;
    public static final ModConfigSpec.BooleanValue ASH_STORMS;
    public static final ModConfigSpec.BooleanValue ELYTRA_UPDRAFTS;
    public static final ModConfigSpec.BooleanValue CHAR_TREES;
    public static final ModConfigSpec.BooleanValue STORMS_WRATH;
    public static final ModConfigSpec.IntValue WRATH_THRESHOLD;
    public static final ModConfigSpec.BooleanValue STORM_WARY_ANIMALS;
    public static final ModConfigSpec.BooleanValue WIND;
    public static final ModConfigSpec.IntValue TURBINE_SECONDS_PER_CHARGE;
    public static final ModConfigSpec.BooleanValue CHARGE_LEAKAGE;
    public static final ModConfigSpec.BooleanValue TEMPEST_ENGINE;
    public static final ModConfigSpec.IntValue TEMPEST_ENGINE_COOLDOWN;
    public static final ModConfigSpec.BooleanValue VOID_STORMS;
    public static final ModConfigSpec.IntValue TREADMILL_SECONDS_PER_CHARGE;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.comment("Storm Collector").push("storm_collector");
        COLLECTOR_CAPACITY = builder
                .comment("Maximum storm charge a single Storm Collector can store.")
                .defineInRange("collectorCapacity", 16, 4, 256);
        COLLECTOR_STRIKE_CHANCE = builder
                .comment("During a thunderstorm, an exposed collector calls down lightning on average once every N ticks.")
                .defineInRange("strikeChance", 600, 20, 72000);
        COLLECTOR_CHARGE_PER_STRIKE = builder
                .comment("Charge gained each time lightning strikes a collector.")
                .defineInRange("chargePerStrike", 4, 1, 64);
        COLLECTOR_RAIN_CHANCE = builder
                .comment("In plain rain, an exposed collector gains 1 charge on average once every N ticks.")
                .defineInRange("rainChargeChance", 2400, 20, 72000);
        COLLECTOR_STRIKE_RADIUS = builder
                .comment("Natural lightning striking within this many blocks charges a collector.",
                        "Bolts made from stored charge or called by players (Channeling, Thunderous) never do.")
                .defineInRange("strikeRadius", 3, 0, 8);
        builder.pop();

        builder.comment("Lightning and fulgurite").push("lightning");
        FULGURITE_RADIUS = builder
                .comment("How far (in blocks) lightning can fuse sand into fulgurite around the struck block. 0 disables spreading.")
                .defineInRange("fulguriteRadius", 2, 0, 4);
        FULGURITE_CHANCE = builder
                .comment("Base chance for each nearby sand block to fuse. The struck block itself always fuses.")
                .defineInRange("fulguriteChance", 0.35, 0.0, 1.0);
        TRANSMUTATION_RADIUS = builder
                .comment("Dropped items within this many blocks of a strike are checked for lightning transmutation recipes.")
                .defineInRange("transmutationRadius", 3.0, 0.5, 8.0);
        TRANSMUTATION_LIMIT = builder
                .comment("Maximum number of items a single strike can transmute.")
                .defineInRange("transmutationLimit", 16, 1, 256);
        GEODE_RADIUS = builder
                .comment("Budding fulgurite within this many blocks of a strike (or a grounded strike) is charged and grows.")
                .defineInRange("geodeRadius", 32, 4, 64);
        GEODE_GROWTH_PER_STRIKE = builder
                .comment("Growth attempts each budding fulgurite block gets per strike.")
                .defineInRange("geodeGrowthPerStrike", 3, 1, 16);
        CROP_RADIUS = builder
                .comment("Crops within this many blocks of a strike may be fertilized, as if by bone meal.")
                .defineInRange("cropRadius", 4, 0, 8);
        CROP_GROWTH_CHANCE = builder
                .comment("Chance for each crop in range to be fertilized by a strike.")
                .defineInRange("cropGrowthChance", 0.75, 0.0, 1.0);
        SCORCH_MARKS = builder
                .comment("Strikes burn branching Lichtenberg figures into grass. The marks heal back into grass over a few minutes.")
                .define("scorchMarks", true);
        CHAR_TREES = builder
                .comment("Lightning chars the trunk of the tree it hits into Thunderstruck Logs. Only trees with natural leaves near",
                        "the strike burn, so log-built walls and roofs are spared.")
                .define("charTrees", true);
        builder.pop();

        builder.comment("Storm Kite").push("storm_kite");
        KITE_STRIKE_CHANCE = builder
                .comment("In a thunderstorm, a flying kite draws lightning on average once every N ticks.")
                .defineInRange("kiteStrikeChance", 400, 20, 72000);
        KITE_CHARGE_PER_STRIKE = builder
                .comment("Charge that runs down the string each time the kite is struck.")
                .defineInRange("kiteChargePerStrike", 3, 1, 64);
        KITE_SEEDS_STORMS = builder
                .comment("A kite flown in plain rain draws the thunder in: the rain turns into a thunderstorm after kiteSeedSeconds,",
                        "unless every kite comes down first. Once per rain.")
                .define("kiteSeedsStorms", true);
        KITE_SEED_SECONDS = builder
                .comment("Seconds a kite has to fly in the rain before the storm it calls breaks.")
                .defineInRange("kiteSeedSeconds", 60, 5, 3600);
        builder.pop();

        builder.comment("Stormcaller Hammer").push("stormcaller_hammer");
        HAMMER_ARC_DAMAGE = builder
                .comment("Damage dealt by each lightning arc of a charged hit.")
                .defineInRange("arcDamage", 4.0, 0.0, 100.0);
        HAMMER_ARC_RANGE = builder
                .comment("Maximum distance an arc can jump between two targets.")
                .defineInRange("arcRange", 6.0, 1.0, 16.0);
        HAMMER_ARC_JUMPS = builder
                .comment("Maximum number of additional targets a charged hit can chain to.")
                .defineInRange("arcJumps", 4, 0, 16);
        HAMMER_OVERLOAD_MULTIPLIER = builder
                .comment("Arc damage multiplier when striking a target that already has Static Charge.")
                .defineInRange("overloadMultiplier", 1.75, 1.0, 10.0);
        HAMMER_CALL_RANGE = builder
                .comment("Reach, in blocks, of the hammer's call-lightning ability.")
                .defineInRange("callLightningRange", 48, 8, 128);
        HAMMER_STORM_CHARGE_CHANCE = builder
                .comment("While held under an open, stormy sky the hammer gains 1 charge on average once every N ticks.")
                .defineInRange("stormChargeChance", 600, 20, 72000);
        builder.pop();

        builder.comment("Storm Wisp").push("storm_wisp");
        WISPS_FADE_AFTER_STORM = builder
                .comment("Naturally spawned Storm Wisps fade away shortly after the thunderstorm ends.")
                .define("fadeAfterStorm", true);
        builder.pop();

        builder.comment("Storm fronts").push("storm_front");
        THUNDERSTORM_CHANCE = builder
                .comment("Chance that a rain comes as a thunderstorm. Vanilla's own timers only make one now and then (one storm",
                        "every 17 in-game days on average); at 0.5 one rain in two brings thunder, about three times as many storms.",
                        "0 leaves vanilla's weather alone.")
                .defineInRange("thunderstormChance", 0.5, 0.0, 1.0);
        CLEAR_WEATHER_SCALE = builder
                .comment("How long clear spells last, as a fraction of vanilla's. Lower values bring rain, and storms, more often.")
                .defineInRange("clearWeatherScale", 1.0, 0.1, 1.0);
        EARLY_FIRST_STORM = builder
                .comment("A new world's first rain comes after 30 to 45 minutes, and always as a thunderstorm.")
                .define("earlyFirstStorm", true);
        DRY_STORMS = builder
                .comment("Thunderstorms also bring lightning, without rain, to deserts, badlands and savannas (#stormcatcher:dry_storms).")
                .define("dryStorms", true);
        CONDUCTIVE_TARGETING = builder
                .comment("During thunderstorms, players in the open wearing or holding #stormcatcher:conductive_gear draw lightning.")
                .define("conductiveTargeting", true);
        CONDUCTIVE_STRIKE_CHANCE = builder
                .comment("Each piece of conductive gear gives a 1 in N chance per tick of being struck (scaled by the storm's tier,",
                        "doubled above y = 100; never on Peaceful, half as often on Easy, half again as often on Hard).")
                .defineInRange("conductiveStrikeChance", 6000, 100, 1000000);
        BALL_LIGHTNING_CHANCE = builder
                .comment("Chance that a natural strike during a Supercell or Tempest leaves a Ball Lightning behind.")
                .defineInRange("ballLightningChance", 0.08, 0.0, 1.0);
        HAIL = builder
                .comment("Supercells and Tempests hail around players. Helmets, roofs and trees keep it off. It stings for half a",
                        "heart on Normal (a quarter on Easy, more on Hard, none on Peaceful).")
                .define("hail", true);
        HAIL_PER_SECOND = builder
                .comment("Hailstones falling per second around each player in a Supercell (twice as many in a Tempest).")
                .defineInRange("hailPerSecond", 6.0, 0.0, 40.0);
        SPOOKED_HORSES = builder
                .comment("Horses near a lightning strike may rear up and throw their rider. Stormsteeds never do.")
                .define("spookedHorses", true);
        GROUNDED_PHANTOMS = builder
                .comment("Phantoms never spawn while it thunders.")
                .define("groundedPhantoms", true);
        FORESHADOWING = builder
                .comment("Distant thunder rumbles during the last three minutes before a thunderstorm.")
                .define("foreshadowing", true);
        STORMS_WRATH = builder
                .comment("Supercells and Tempests punish greed: big clusters of Storm Collectors may draw Arc Wraiths down on them.")
                .define("stormsWrath", true);
        WRATH_THRESHOLD = builder
                .comment("Collectors within 32 blocks of a player (a Storm Array counts double) that can draw the storm's wrath.")
                .defineInRange("wrathThreshold", 12, 1, 1000);
        ASH_STORMS = builder
                .comment("Every so often an ash storm brings dry lightning to the Nether's basalt deltas.")
                .define("ashStorms", true);
        VOID_STORMS = builder
                .comment("Every so often a void storm brings purple lightning to the End's outer islands.")
                .define("voidStorms", true);
        ELYTRA_UPDRAFTS = builder
                .comment("Gliding on elytra through thunderstorm rain lifts you on updrafts.")
                .define("elytraUpdrafts", true);
        STORM_WARY_ANIMALS = builder
                .comment("In thunderstorms, tamed wolves stay close to their owner, cats and farm animals look for cover, parrots fret",
                        "and villagers head home (already in the last minutes before the storm).")
                .define("stormWaryAnimals", true);
        builder.pop();

        builder.comment("Wind").push("wind");
        WIND = builder
                .comment("A world-wide wind that shifts with the weather: it drifts arrows and thrown items, pushes elytra flyers,",
                        "turns Weather Vanes and drives Aeolian Turbines. Off means dead calm.")
                .define("wind", true);
        TURBINE_SECONDS_PER_CHARGE = builder
                .comment("Seconds an Aeolian Turbine needs to make one charge in full wind at y = 128 or higher, with no turbine nearby.",
                        "Weaker wind, lower ground and neighbouring turbines all slow it down.")
                .defineInRange("turbineSecondsPerCharge", 240, 10, 72000);
        builder.pop();

        builder.comment("Treadmill").push("treadmill");
        TREADMILL_SECONDS_PER_CHARGE = builder
                .comment("Seconds a creature must walk a Treadmill to make one charge (a sprinting player counts double).")
                .defineInRange("treadmillSecondsPerCharge", 180, 10, 72000);
        builder.pop();

        builder.comment("Stored charge").push("charge");
        CHARGE_LEAKAGE = builder
                .comment("Charged gear left away from a player (in a chest, an item frame, on the ground) leaks 1 charge per in-game day.",
                        "Leyden Jars are insulated and never leak.")
                .define("chargeLeakage", true);
        builder.pop();

        builder.comment("Tempest Engine").push("tempest_engine");
        TEMPEST_ENGINE = builder
                .comment("Tempest Engines may change the weather. Off makes them inert.")
                .define("tempestEngine", true);
        TEMPEST_ENGINE_COOLDOWN = builder
                .comment("Ticks after a Tempest Engine fires before any engine on the server can fire again (24000 = one day).")
                .defineInRange("tempestEngineCooldown", 24000, 0, 1728000);
        builder.pop();

        builder.comment("Static Charge").push("static_charge");
        STATIC_OVERLOAD_DAMAGE = builder
                .comment("Damage of the Overload that triggers when Static Charge III gains yet another stack.")
                .defineInRange("staticOverloadDamage", 6.0, 0.0, 100.0);
        builder.pop();

        builder.comment("Grounding Rod").push("grounding_rod");
        GROUNDING_RADIUS = builder
                .comment("Natural lightning striking within this many blocks of a Grounding Rod is drawn harmlessly onto the rod.")
                .defineInRange("groundingRadius", 24, 4, 64);
        STATIC_DRAIN_RADIUS = builder
                .comment("Creatures within this many blocks of a Grounding Rod lose their Static Charge.")
                .defineInRange("staticDrainRadius", 4.0, 1.0, 16.0);
        builder.pop();

        builder.comment("Arc Lamp").push("arc_lamp");
        ARC_LAMP_BURN_TICKS = builder
                .comment("Ticks an Arc Lamp shines on one charge (2400 = two minutes).")
                .defineInRange("arcLampBurnTicks", 2400, 20, 72000);
        ARC_LAMP_RADIUS = builder
                .comment("No monster spawns naturally within this many blocks of a lit Arc Lamp.")
                .defineInRange("arcLampRadius", 24, 4, 64);
        builder.pop();

        builder.comment("Lightning Detector").push("lightning_detector");
        DETECTOR_RANGE = builder
                .comment("Strikes within this many blocks make a Lightning Detector pulse; closer strikes give a stronger signal.")
                .defineInRange("detectorRange", 64, 8, 128);
        builder.pop();

        builder.comment("Tesla Coil").push("tesla_coil");
        TESLA_RANGE = builder
                .comment("Reach of a Tesla Coil's arcs, in blocks.")
                .defineInRange("teslaRange", 8.0, 2.0, 32.0);
        TESLA_DAMAGE = builder
                .comment("Damage of each zap. Every zap also adds a stack of Static Charge.")
                .defineInRange("teslaDamage", 4.0, 0.0, 100.0);
        TESLA_INTERVAL = builder
                .comment("Ticks between zaps (halved while overcharged by a thunderstorm). One storm charge pays for four zaps.")
                .defineInRange("teslaInterval", 20, 2, 1200);
        builder.pop();

        builder.comment("Van de Graaff Generator").push("van_de_graaff_generator");
        GENERATOR_CRANKS_PER_CHARGE = builder
                .comment("Turns of the crank per storm charge. Each turn costs the player a little hunger.")
                .defineInRange("generatorCranksPerCharge", 20, 1, 1000);
        builder.pop();

        builder.comment("Storm Transformer").push("storm_transformer");
        TRANSFORMER_FE_PER_CHARGE = builder
                .comment("NeoForge Energy (FE) a Storm Transformer makes from one storm charge.")
                .defineInRange("transformerFePerCharge", 10000, 1, 1000000);
        builder.pop();

        builder.comment("Lichtenberg Marks").push("lichtenberg_marks");
        LICHTENBERG_COOLDOWN = builder
                .comment("Minimum ticks between two Lichtenberg Marks (6000 = five minutes).")
                .defineInRange("lichtenbergCooldown", 6000, 0, 1728000);
        builder.pop();

        SPEC = builder.build();
    }

    private StormcatcherConfig() {
    }
}
