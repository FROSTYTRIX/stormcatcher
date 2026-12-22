package net.frostytrix.stormcatcher.gametest;

import java.util.List;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.block.StormBarometerBlock;
import net.frostytrix.stormcatcher.block.StormCollectorBlock;
import net.frostytrix.stormcatcher.block.WeatherState;
import net.frostytrix.stormcatcher.block.entity.StormCollectorBlockEntity;
import net.frostytrix.stormcatcher.entity.StormWisp;
import net.frostytrix.stormcatcher.event.LightningEvents;
import net.frostytrix.stormcatcher.registry.ModBlocks;
import net.frostytrix.stormcatcher.registry.ModDataComponents;
import net.frostytrix.stormcatcher.registry.ModEffects;
import net.frostytrix.stormcatcher.registry.ModEntities;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.util.StormCharge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.jetbrains.annotations.Nullable;

/**
 * Server-side regression tests. Run headless with {@code ./gradlew runGameTestServer}, or in a dev client with
 * {@code /test runall}. Positions are relative to the test: y = 1 is the platform floor, so tests build from y = 2.
 */
@GameTestHolder(Stormcatcher.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StormcatcherGameTests {
    static final String PLATFORM = "gametest/platform";
    static final BlockPos CENTER = new BlockPos(2, 2, 2);

    private StormcatcherGameTests() {
    }

    @GameTest(template = PLATFORM)
    public static void lightningFusesSandIntoFulgurite(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(1, 2, 1, 3, 3, 3)) {
            helper.setBlock(pos, Blocks.SAND);
        }
        BlockPos struck = new BlockPos(2, 3, 2);
        strike(helper, struck.above(), LightningEvents.ARTIFICIAL_BOLT_TAG);
        helper.assertBlockPresent(ModBlocks.FULGURITE.get(), struck);
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void naturalLightningChargesCollector(GameTestHelper helper) {
        helper.setBlock(CENTER, ModBlocks.STORM_COLLECTOR.get());
        strike(helper, new BlockPos(3, 2, 2), null);
        StormCollectorBlockEntity collector = helper.getBlockEntity(CENTER);
        int expected = StormcatcherConfig.COLLECTOR_CHARGE_PER_STRIKE.get();
        helper.assertTrue(collector.getCharge() == expected, "Expected " + expected + " charge but found " + collector.getCharge());
        helper.assertBlockProperty(CENTER, StormCollectorBlock.LEVEL, level -> level > 0, "Charged collector should light up");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void artificialLightningDoesNotChargeCollector(GameTestHelper helper) {
        helper.setBlock(CENTER, ModBlocks.STORM_COLLECTOR.get());
        strike(helper, new BlockPos(3, 2, 2), LightningEvents.ARTIFICIAL_BOLT_TAG);
        StormCollectorBlockEntity collector = helper.getBlockEntity(CENTER);
        helper.assertTrue(collector.getCharge() == 0, "Bottled or hammer lightning must not pay charge back");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void collectorFillsGlassBottles(GameTestHelper helper) {
        helper.setBlock(CENTER, ModBlocks.STORM_COLLECTOR.get());
        StormCollectorBlockEntity collector = helper.getBlockEntity(CENTER);
        collector.setCharge(3);

        BlockPos absolute = helper.absolutePos(CENTER);
        int signal = helper.getBlockState(CENTER).getAnalogOutputSignal(helper.getLevel(), absolute);
        helper.assertTrue(signal > 0, "Comparator should read a charged collector");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
        helper.useBlock(CENTER, player);
        helper.assertTrue(player.getMainHandItem().is(ModItems.BOTTLED_LIGHTNING.get()), "Glass bottle was not filled");
        helper.assertTrue(collector.getCharge() == 2, "Filling a bottle should cost exactly 1 charge");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void minedCollectorKeepsItsCharge(GameTestHelper helper) {
        helper.setBlock(CENTER, ModBlocks.STORM_COLLECTOR.get());
        helper.<StormCollectorBlockEntity>getBlockEntity(CENTER).setCharge(5);
        helper.getLevel().destroyBlock(helper.absolutePos(CENTER), true);

        List<ItemEntity> drops = helper.getEntities(EntityType.ITEM, CENTER, 2.0);
        boolean keptCharge = drops.stream().map(ItemEntity::getItem).anyMatch(stack ->
                stack.is(ModItems.STORM_COLLECTOR.get()) && stack.getOrDefault(ModDataComponents.STORM_CHARGE.get(), 0) == 5);
        helper.assertTrue(keptCharge, "The dropped collector should carry its 5 charge");
        helper.succeed();
    }

    /** Own batch: it changes the global weather, which would otherwise disturb the collector tests. */
    @GameTest(template = PLATFORM, batch = "weather", timeoutTicks = 200)
    public static void barometerReportsThunderstorms(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        level.setWeatherParameters(0, 6000, true, true);
        level.setRainLevel(1.0F);
        level.setThunderLevel(1.0F);
        helper.setBlock(CENTER, ModBlocks.STORM_BAROMETER.get());

        BlockPos absolute = helper.absolutePos(CENTER);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertBlockProperty(CENTER, StormBarometerBlock.WEATHER, WeatherState.THUNDER))
                .thenExecute(() -> helper.assertTrue(helper.getBlockState(CENTER).getSignal(level, absolute, Direction.UP) == 15,
                        "A thunderstorm should give full redstone power"))
                .thenExecute(() -> {
                    level.setWeatherParameters(6000, 0, false, false);
                    level.setRainLevel(0.0F);
                    level.setThunderLevel(0.0F);
                })
                .thenSucceed();
    }

    /** Placed the way a player does it, with a click on each side of a stone. */
    @GameTest(template = PLATFORM)
    public static void barometerHangsOnWalls(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos stone = CENTER.above();
        helper.setBlock(stone, Blocks.STONE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack barometers = new ItemStack(ModItems.STORM_BAROMETER.get(), 6);
        player.setItemInHand(InteractionHand.MAIN_HAND, barometers);
        for (Direction side : Direction.values()) {
            BlockPos clicked = helper.absolutePos(stone);
            barometers.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(clicked).relative(side, 0.5), side, clicked, false)));

            BlockPos pos = stone.relative(side);
            helper.assertBlockProperty(pos, StormBarometerBlock.FACE, side == Direction.UP ? AttachFace.FLOOR
                    : side == Direction.DOWN ? AttachFace.CEILING : AttachFace.WALL);
            if (side.getAxis().isHorizontal()) {
                helper.assertBlockProperty(pos, StormBarometerBlock.FACING, side);
            }
            VoxelShape shape = helper.getBlockState(pos).getShape(level, helper.absolutePos(pos));
            boolean positive = side.getAxisDirection() == Direction.AxisDirection.POSITIVE;
            helper.assertTrue(positive ? shape.min(side.getAxis()) == 0.0 : shape.max(side.getAxis()) == 1.0,
                    "The barometer should touch the " + side + " side of the stone");
        }

        helper.setBlock(stone, Blocks.AIR);
        for (Direction side : Direction.values()) {
            BlockPos pos = stone.relative(side);
            if (side == Direction.UP) {
                helper.assertBlockPresent(ModBlocks.STORM_BAROMETER.get(), pos);
            } else {
                helper.assertBlockNotPresent(ModBlocks.STORM_BAROMETER.get(), pos);
            }
        }
        helper.assertItemEntityCountIs(ModItems.STORM_BAROMETER.get(), stone, 3.0, 5);
        helper.succeed();
    }

    /** Worlds from before barometers could hang only saved the weather. */
    @GameTest(template = PLATFORM)
    public static void olderBarometersStayOnTheFloor(GameTestHelper helper) {
        BlockState lying = ModBlocks.STORM_BAROMETER.get().defaultBlockState().setValue(StormBarometerBlock.WEATHER, WeatherState.RAIN);
        CompoundTag saved = NbtUtils.writeBlockState(lying);
        saved.getCompound("Properties").remove("face");
        saved.getCompound("Properties").remove("facing");
        BlockState loaded = NbtUtils.readBlockState(helper.getLevel().holderLookup(Registries.BLOCK), saved);
        helper.assertTrue(loaded == lying && loaded.getValue(StormBarometerBlock.FACE) == AttachFace.FLOOR, "It should load as it was: " + loaded);
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void chargedHammerArcsBetweenHostiles(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack hammer = chargedHammer();
        Zombie first = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 2, 2));
        Zombie second = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 2, 2));

        hammer.getItem().hurtEnemy(hammer, first, player);
        helper.assertTrue(first.hasEffect(ModEffects.STATIC_CHARGE), "The struck target should be Static Charged");
        helper.assertTrue(second.hasEffect(ModEffects.STATIC_CHARGE), "The arc should have jumped to the second zombie");
        helper.assertTrue(second.getHealth() < second.getMaxHealth(), "The arc should damage the second zombie");
        helper.assertTrue(StormCharge.get(hammer) == StormCharge.capacity(hammer) - 1, "A charged hit costs 1 charge");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void hammerOverloadsStaticChargedTargets(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack hammer = chargedHammer();
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, CENTER);
        zombie.addEffect(new MobEffectInstance(ModEffects.STATIC_CHARGE, 200, 0));
        float healthBefore = zombie.getHealth();

        hammer.getItem().hurtEnemy(hammer, zombie, player);
        helper.assertFalse(zombie.hasEffect(ModEffects.STATIC_CHARGE), "An overload consumes Static Charge");
        float arcDamage = StormcatcherConfig.HAMMER_ARC_DAMAGE.get().floatValue();
        helper.assertTrue(healthBefore - zombie.getHealth() > arcDamage, "An overload hits harder than a plain arc");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void hammerWielderAbsorbsNaturalLightning(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.STORMCALLER_HAMMER.get()));
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(helper.getLevel());
        helper.assertTrue(bolt != null, "Could not create a lightning bolt");

        boolean cancelled = EventHooks.onEntityStruckByLightning(player, bolt);
        helper.assertTrue(cancelled, "Hammer wielders are immune to lightning");
        ItemStack held = player.getMainHandItem();
        helper.assertTrue(StormCharge.get(held) == StormCharge.capacity(held),
                "Natural lightning should fully charge the hammer");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void lightningHealsStormWisps(GameTestHelper helper) {
        StormWisp wisp = helper.spawnWithNoFreeWill(ModEntities.STORM_WISP.get(), new BlockPos(2, 3, 2));
        wisp.setHealth(2.0F);
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(helper.getLevel());
        helper.assertTrue(bolt != null, "Could not create a lightning bolt");

        wisp.thunderHit(helper.getLevel(), bolt);
        helper.assertTrue(wisp.getHealth() == wisp.getMaxHealth(), "Lightning should fully heal a Storm Wisp");
        helper.assertFalse(wisp.isOnFire(), "Storm Wisps are not set alight by lightning");
        helper.assertFalse(wisp.addEffect(new MobEffectInstance(ModEffects.STATIC_CHARGE, 100, 0)), "Storm Wisps shrug off Static Charge");
        helper.succeed();
    }

    private static ItemStack chargedHammer() {
        ItemStack hammer = new ItemStack(ModItems.STORMCALLER_HAMMER.get());
        StormCharge.set(hammer, StormCharge.capacity(hammer));
        return hammer;
    }

    /** Spawns a visual-only bolt on top of {@code relativeTop}, so the struck block is the one just below it. */
    static void strike(GameTestHelper helper, BlockPos relativeTop, @Nullable String tag) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(helper.getLevel());
        if (bolt == null) {
            helper.fail("Could not create a lightning bolt");
            return;
        }
        bolt.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(relativeTop)));
        bolt.setVisualOnly(true);
        if (tag != null) {
            bolt.addTag(tag);
        }
        helper.getLevel().addFreshEntity(bolt);
    }
}
