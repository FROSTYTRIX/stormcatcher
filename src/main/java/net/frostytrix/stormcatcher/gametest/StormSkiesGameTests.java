package net.frostytrix.stormcatcher.gametest;

import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.CENTER;
import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.PLATFORM;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.block.AeolianTurbineBlock;
import net.frostytrix.stormcatcher.block.FulguriteGlassBlock;
import net.frostytrix.stormcatcher.block.RainCondenserBlock;
import net.frostytrix.stormcatcher.block.ScorchedStoneBlock;
import net.frostytrix.stormcatcher.block.TempestEngineBlock;
import net.frostytrix.stormcatcher.block.WeatherVaneBlock;
import net.frostytrix.stormcatcher.block.entity.AeolianTurbineBlockEntity;
import net.frostytrix.stormcatcher.block.entity.RainCondenserBlockEntity;
import net.frostytrix.stormcatcher.block.entity.TempestEngineBlockEntity;
import net.frostytrix.stormcatcher.entity.ThrownFulgurLance;
import net.frostytrix.stormcatcher.event.StaticBees;
import net.frostytrix.stormcatcher.event.StormAnimals;
import net.frostytrix.stormcatcher.registry.ModBlocks;
import net.frostytrix.stormcatcher.registry.ModEffects;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.util.OpenSky;
import net.frostytrix.stormcatcher.weather.LichtenbergScorch;
import net.frostytrix.stormcatcher.weather.StormFront;
import net.frostytrix.stormcatcher.weather.StormTier;
import net.frostytrix.stormcatcher.weather.Wind;
import net.frostytrix.stormcatcher.weather.WindEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The wind and what it drives (projectile drift, the Weather Vane, the Aeolian Turbine), the Fulgur Lance, the Rain
 * Condenser, flickering fulgurite glass, scorched stone, Static Bees, storm-wary animals and the Tempest Engine. Tests
 * that set the wind share the "wind" batch and put it back to a calm breeze before they return.
 */
@GameTestHolder(Stormcatcher.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StormSkiesGameTests {
    private static final float CALM = 0.15F;

    private StormSkiesGameTests() {
    }

    private static void calm(ServerLevel level) {
        Wind.get(level.getServer()).set(level, 0.0F, CALM);
    }

    @GameTest(template = PLATFORM, batch = "wind", skyAccess = true)
    public static void windDriftsProjectiles(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Wind.get(level.getServer()).set(level, 90.0F, 1.0F);
        Wind.State wind = Wind.current(level);
        helper.assertTrue(wind.compass16() == 4 && wind.compass8() == 2, "A heading of 90 is a wind from the east");
        helper.assertTrue(Math.abs(wind.push().x + 1.0) < 1.0E-4 && Math.abs(wind.push().z) < 1.0E-4, "...which blows toward the west");

        Vec3 start = helper.absoluteVec(new Vec3(2.5, 3.5, 2.5));
        Snowball snowball = new Snowball(level, start.x, start.y, start.z);
        snowball.setDeltaMovement(0.0, 0.0, 0.5);
        helper.assertTrue(WindEffects.drift(snowball, wind) && snowball.getDeltaMovement().x < 0.0, "Thrown things drift downwind");
        helper.assertFalse(WindEffects.drift(snowball, Wind.CALM), "Still air pushes nothing");
        calm(level);
        helper.succeed();
    }

    @GameTest(template = PLATFORM, batch = "wind", skyAccess = true)
    public static void weatherVaneReadsTheWind(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Wind.get(level.getServer()).set(level, 90.0F, 0.6F);
        helper.setBlock(CENTER, ModBlocks.WEATHER_VANE.get());
        BlockPos vane = helper.absolutePos(CENTER);
        BlockState read = WeatherVaneBlock.read(level, vane, level.getBlockState(vane));
        helper.assertTrue(read.getValue(WeatherVaneBlock.DIRECTION) == 4, "The vane swings to point east, into the wind");
        helper.assertTrue(read.getValue(WeatherVaneBlock.POWER) == 9, "Its signal is as strong as the wind (60% -> 9)");
        helper.assertTrue(read.getAnalogOutputSignal(level, vane) == 5, "A comparator reads east as 5");
        helper.assertTrue(level.getSignal(vane, Direction.EAST) == 9, "...and the vane powers its neighbours");
        calm(level);
        helper.succeed();
    }

    @GameTest(template = PLATFORM, batch = "wind", skyAccess = true)
    public static void aeolianTurbineCatchesTheWind(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Wind.get(level.getServer()).set(level, 0.0F, 1.0F);
        helper.setBlock(CENTER, ModBlocks.AEOLIAN_TURBINE.get());
        BlockPos turbinePos = helper.absolutePos(CENTER);
        float alone = AeolianTurbineBlockEntity.output(level, turbinePos);
        helper.assertTrue(alone > 0.0F, "A turbine under open sky catches the wind");

        AeolianTurbineBlockEntity turbine = helper.getBlockEntity(CENTER);
        turbine.spin(level, StormcatcherConfig.TURBINE_SECONDS_PER_CHARGE.get());
        helper.assertTrue(turbine.getCharge() == 1, "Enough wind makes a charge");
        helper.assertBlockProperty(CENTER, AeolianTurbineBlock.SPINNING, true);

        helper.setBlock(new BlockPos(0, 2, 2), ModBlocks.AEOLIAN_TURBINE.get());
        helper.assertTrue(Math.abs(AeolianTurbineBlockEntity.output(level, turbinePos) - alone / 2.0F) < 1.0E-5,
                "A neighbouring turbine steals half its wind");
        calm(level);
        helper.setBlock(CENTER.above(), Blocks.STONE);
        helper.startSequence()
                // Sky light catches up with the new roof once the light engine has run.
                .thenWaitUntil(() -> helper.assertTrue(AeolianTurbineBlockEntity.output(level, turbinePos) == 0.0F, "A roof stops it"))
                .thenSucceed();
    }

    @GameTest(template = PLATFORM, skyAccess = true)
    public static void fulgurLanceBendsLightning(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 start = helper.absoluteVec(new Vec3(2.5, 3.5, 2.5));
        ThrownFulgurLance lance = new ThrownFulgurLance(level, start.x, start.y, start.z, new ItemStack(ModItems.FULGUR_LANCE.get()));
        lance.setDeltaMovement(0.0, -1.0, 0.0);
        level.addFreshEntity(lance);
        helper.setBlock(new BlockPos(4, 2, 4), Blocks.LIGHTNING_ROD);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(lance.isStuck(), "The lance sticks in the ground"))
                .thenExecute(() -> {
                    LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
                    bolt.moveTo(helper.absoluteVec(new Vec3(0.5, 2.0, 0.5)));
                    helper.assertTrue(ThrownFulgurLance.attract(level, bolt).orElse(null) == lance, "A stuck lance draws the bolt");
                    helper.assertTrue(bolt.position().distanceTo(lance.position()) < 1.0E-6, "...right onto itself");

                    lance.thunderHit(level, bolt);
                    helper.assertTrue(lance.getLance().getDamageValue() == ThrownFulgurLance.STRIKE_WEAR, "Each strike wears it");

                    LightningBolt onRod = EntityType.LIGHTNING_BOLT.create(level);
                    onRod.moveTo(helper.absoluteVec(new Vec3(4.5, 3.0, 4.5)));
                    helper.assertTrue(ThrownFulgurLance.attract(level, onRod).isEmpty(), "A bolt on a lightning rod stays there");
                    lance.discard();
                })
                .thenSucceed();
    }

    @GameTest(template = PLATFORM)
    public static void rainCondenserFillsBuckets(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(CENTER, ModBlocks.RAIN_CONDENSER.get());
        RainCondenserBlockEntity condenser = helper.getBlockEntity(CENTER);
        for (int second = 0; second < 20; second++) {
            condenser.collect(RainCondenserBlockEntity.RAIN_RATE);
        }
        helper.assertTrue(condenser.getWater() == 1000, "Twenty seconds of rain make a bucket");
        helper.assertBlockProperty(CENTER, RainCondenserBlock.LEVEL, 1);

        IFluidHandler pipe = level.getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(CENTER), Direction.UP);
        helper.assertTrue(pipe != null && pipe.fill(new FluidStack(Fluids.WATER, 100), IFluidHandler.FluidAction.EXECUTE) == 0,
                "Nothing can be pumped in");
        FluidStack drained = pipe.drain(1000, IFluidHandler.FluidAction.EXECUTE);
        helper.assertTrue(drained.is(Fluids.WATER) && drained.getAmount() == 1000, "Pipes drain its water");
        helper.assertBlockProperty(CENTER, RainCondenserBlock.LEVEL, 0);
        helper.assertTrue(condenser.collect(RainCondenserBlockEntity.CAPACITY * 2) == RainCondenserBlockEntity.CAPACITY, "It holds four buckets");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void fulguriteGlassFlickersWithLightning(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(new BlockPos(1, 2, 1), ModBlocks.FULGURITE_GLASS.get());
        helper.setBlock(new BlockPos(3, 2, 3), ModBlocks.FULGURITE_GLASS_PANE.get());
        helper.assertTrue(FulguriteGlassBlock.flickerAround(level, helper.absolutePos(CENTER)) == 2, "A strike lights both up");
        helper.assertBlockProperty(new BlockPos(1, 2, 1), FulguriteGlassBlock.FLICKER, true);
        BlockPos glass = helper.absolutePos(new BlockPos(1, 2, 1));
        helper.assertTrue(level.getBlockState(glass).getLightEmission(level, glass) == FulguriteGlassBlock.FLICKER_LIGHT, "...with light");
        helper.startSequence()
                .thenWaitUntil(() -> {
                    helper.assertBlockProperty(new BlockPos(1, 2, 1), FulguriteGlassBlock.FLICKER, false);
                    helper.assertBlockProperty(new BlockPos(3, 2, 3), FulguriteGlassBlock.FLICKER, false);
                })
                .thenSucceed();
    }

    @GameTest(template = PLATFORM, timeoutTicks = 100)
    public static void lightningScorchesStoneThatWeathers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 4, 1, 4)) {
            helper.setBlock(pos, Blocks.STONE);
        }
        helper.assertTrue(LichtenbergScorch.scorch(level, helper.absolutePos(CENTER)) > 0, "A strike on bare stone leaves a scorch mark");
        helper.assertBlockPresent(ModBlocks.SCORCHED_STONE.get(), new BlockPos(2, 1, 2));
        BlockPos mark = helper.absolutePos(new BlockPos(2, 1, 2));
        for (int tick = 0; tick < 400 && level.getBlockState(mark).is(ModBlocks.SCORCHED_STONE.get()); tick++) {
            level.getBlockState(mark).randomTick(level, mark, level.getRandom());
        }
        helper.assertBlockPresent(Blocks.STONE, new BlockPos(2, 1, 2));
        helper.assertFalse(ModBlocks.SCORCHED_STONE.get().defaultBlockState().setValue(ScorchedStoneBlock.PERSISTENT, true).isRandomlyTicking(),
                "Hand-placed scorched stone never weathers");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void staticBeesChargeAndTendTheCrops(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Bee bee = helper.spawnWithNoFreeWill(EntityType.BEE, CENTER);
        helper.assertTrue(StaticBees.electrify(level, bee) && StaticBees.isStatic(bee), "Lightning makes a Static Bee");
        helper.assertFalse(StaticBees.electrify(level, bee), "...only once");

        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(4, 2, 0));
        pig.hurt(level.damageSources().sting(bee), 1.0F);
        helper.assertTrue(pig.hasEffect(ModEffects.STATIC_CHARGE), "Its sting carries Static Charge");

        for (int z = 0; z < 5; z++) {
            helper.setBlock(new BlockPos(0, 1, z), Blocks.FARMLAND);
            helper.setBlock(new BlockPos(0, 2, z), Blocks.WHEAT);
        }
        helper.setBlock(new BlockPos(3, 2, 3), Blocks.BEEHIVE);
        BeehiveBlockEntity hive = helper.getBlockEntity(new BlockPos(3, 2, 3));
        hive.addOccupant(bee);
        BlockPos hivePos = helper.absolutePos(new BlockPos(3, 2, 3));
        helper.assertTrue(StaticBees.staticOccupants(level, hivePos) == 1, "The hive keeps its static bee");
        helper.assertTrue(StaticBees.pulseHive(level, hivePos) == 1, "In a storm, the hive's static bee grows a crop");
        boolean grew = BlockPos.betweenClosedStream(0, 2, 0, 0, 2, 4)
                .anyMatch(pos -> helper.getBlockState(pos).getValue(CropBlock.AGE) > 0);
        helper.assertTrue(grew, "...one of the wheat plants nearby");
        helper.succeed();
    }

    @GameTest(template = PLATFORM, skyAccess = true)
    public static void animalsSeekCoverFromTheStorm(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 2; z++) {
                helper.setBlock(new BlockPos(x, 4, z), Blocks.STONE);
            }
        }
        Cat cat = helper.spawnWithNoFreeWill(EntityType.CAT, new BlockPos(2, 2, 4));
        Wolf stray = helper.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(4, 2, 4));
        BlockPos sheltered = helper.absolutePos(new BlockPos(2, 2, 0));
        helper.startSequence()
                // Sky light catches up with the new roof once the light engine has run.
                .thenWaitUntil(() -> helper.assertFalse(OpenSky.above(level, sheltered), "The roof shades the ground"))
                // A freshly spawned cat needs a few ticks to land before it can plan a path.
                .thenIdle(5)
                .thenExecute(() -> {
                    helper.assertTrue(StormAnimals.react(level, cat), "A cat out in the storm heads for the roof");
                    helper.assertTrue(cat.getNavigation().isInProgress(), "...on its way");
                    helper.assertFalse(StormAnimals.react(level, stray), "Only a tamed wolf stays by its owner");
                })
                .thenSucceed();
    }

    @GameTest(template = PLATFORM, skyAccess = true)
    public static void animalsShutOutOfShelterWaitNearIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // A raised floor, so the gap under the platform lies beyond the nearest roof, and on it a roofed nook walled in on
        // every side: shelter in sight, out of reach.
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                helper.setBlock(new BlockPos(x, 2, z), Blocks.STONE);
            }
        }
        for (int x = 1; x <= 3; x++) {
            for (int z = 0; z <= 2; z++) {
                if (x != 2 || z != 1) {
                    helper.setBlock(new BlockPos(x, 3, z), Blocks.STONE);
                    helper.setBlock(new BlockPos(x, 4, z), Blocks.STONE);
                }
                helper.setBlock(new BlockPos(x, 5, z), Blocks.STONE);
            }
        }
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(2, 3, 3));
        BlockPos nook = helper.absolutePos(new BlockPos(2, 3, 1));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertFalse(OpenSky.above(level, nook), "The roof shades the nook"))
                .thenIdle(5)
                .thenExecute(() -> {
                    // A turn on which the cow doesn't look for a new way in (it does every fifth time).
                    cow.tickCount = StormAnimals.REACT_INTERVAL;
                    helper.assertTrue(StormAnimals.react(level, cow), "The cow heads for the roof it saw");
                    Path path = cow.getNavigation().getPath();
                    helper.assertTrue(path != null && !path.canReach() && nook.equals(path.getTarget()), "...though the nook is walled in");
                    while (!path.isDone()) {
                        path.advance();
                    }
                    cow.moveTo(Vec3.atBottomCenterOf(path.getEndNode().asBlockPos()));
                    // A gate opens round the side.
                    helper.setBlock(new BlockPos(1, 3, 1), Blocks.AIR);
                    helper.setBlock(new BlockPos(1, 4, 1), Blocks.AIR);
                    helper.assertTrue(StormAnimals.react(level, cow), "Having got as close as it can, the cow waits by the wall");
                    helper.assertTrue(cow.getNavigation().getPath() == path, "...without hunting for a way in every time");
                    cow.tickCount = 0;
                    helper.assertTrue(StormAnimals.react(level, cow), "Every fifth time it looks again");
                    Path again = cow.getNavigation().getPath();
                    helper.assertTrue(again != null && again.canReach() && nook.equals(again.getTarget()), "...and finds the open gate");
                })
                .thenSucceed();
    }

    @GameTest(template = PLATFORM, batch = "tempest_engine", skyAccess = true)
    public static void tempestEngineCallsTheStorm(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        StormFront front = StormFront.get(level.getServer());
        front.setEngineReadyAt(0L);
        helper.setBlock(CENTER, ModBlocks.TEMPEST_ENGINE.get());
        TempestEngineBlockEntity engine = helper.getBlockEntity(CENTER);
        helper.assertTrue(engine.fire(level, TempestEngineBlock.Mode.SUPERCELL) == TempestEngineBlockEntity.Result.NO_CHARGE,
                "An empty engine can't call a storm");
        engine.setCharge(TempestEngineBlockEntity.CAPACITY);
        helper.assertTrue(engine.fire(level, TempestEngineBlock.Mode.SUPERCELL) == TempestEngineBlockEntity.Result.FIRED, "A full one can");
        helper.assertTrue(level.getLevelData().isRaining() && level.getLevelData().isThundering() && front.getTier() == StormTier.SUPERCELL,
                "...and a Supercell rolls in");
        helper.assertTrue(engine.getCharge() == TempestEngineBlockEntity.CAPACITY - TempestEngineBlock.Mode.SUPERCELL.cost(), "It costs 64 charge");
        helper.assertTrue(engine.fire(level, TempestEngineBlock.Mode.CLEAR) == TempestEngineBlockEntity.Result.COOLING_DOWN,
                "Then every engine rests");
        helper.assertFalse(engine.canSupply(), "Machines can't drain an engine");

        front.setEngineReadyAt(0L);
        int before = engine.getCharge();
        helper.setBlock(CENTER, helper.getBlockState(CENTER).setValue(TempestEngineBlock.MODE, TempestEngineBlock.Mode.RAIN));
        helper.setBlock(CENTER.north(), Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACING, Direction.NORTH));
        helper.pullLever(CENTER.north());
        helper.assertTrue(engine.getCharge() == before - TempestEngineBlock.Mode.RAIN.cost() && !level.getLevelData().isThundering(),
                "A lever on the engine's side fires it, in the mode it shows");

        level.setWeatherParameters(TempestEngineBlockEntity.WEATHER_TICKS, 0, false, false);
        front.setTier(StormTier.NONE);
        front.setEngineReadyAt(0L);
        helper.succeed();
    }
}
