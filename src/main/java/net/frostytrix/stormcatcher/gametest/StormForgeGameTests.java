package net.frostytrix.stormcatcher.gametest;

import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.CENTER;
import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.PLATFORM;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.block.ArcLampBlock;
import net.frostytrix.stormcatcher.block.CopperCableBlock;
import net.frostytrix.stormcatcher.block.ShockFenceBlock;
import net.frostytrix.stormcatcher.block.StormAnvilBlock;
import net.frostytrix.stormcatcher.block.entity.ArcFurnaceBlockEntity;
import net.frostytrix.stormcatcher.block.entity.ChargeNetwork;
import net.frostytrix.stormcatcher.block.entity.StormAnvilBlockEntity;
import net.frostytrix.stormcatcher.block.entity.StormCollectorBlockEntity;
import net.frostytrix.stormcatcher.entity.ArcEel;
import net.frostytrix.stormcatcher.entity.ArcWraith;
import net.frostytrix.stormcatcher.entity.ConductiveArrow;
import net.frostytrix.stormcatcher.event.LightningEvents;
import net.frostytrix.stormcatcher.event.TempestCoreDrops;
import net.frostytrix.stormcatcher.item.RaincloudCrownItem;
import net.frostytrix.stormcatcher.item.TempestMaulItem;
import net.frostytrix.stormcatcher.item.ThunderforgedTraits;
import net.frostytrix.stormcatcher.registry.ModBlocks;
import net.frostytrix.stormcatcher.registry.ModDamageTypes;
import net.frostytrix.stormcatcher.registry.ModDataComponents;
import net.frostytrix.stormcatcher.registry.ModEffects;
import net.frostytrix.stormcatcher.registry.ModEntities;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.util.StormCharge;
import net.frostytrix.stormcatcher.weather.StormsWrath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Copper Cable, the Arc Furnace, Conductive Arrows, the Arc Eel, the Tempest Maul, the Shock Fence, Scorched Sand and
 * Glassed Sandstone, the Raincloud Crown, the Storm Anvil and the Storm's Wrath.
 */
@GameTestHolder(Stormcatcher.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StormForgeGameTests {
    private StormForgeGameTests() {
    }

    @GameTest(template = PLATFORM)
    public static void copperCablesCarryCharge(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(new BlockPos(0, 2, 2), ModBlocks.STORM_COLLECTOR.get());
        StormCollectorBlockEntity collector = helper.getBlockEntity(new BlockPos(0, 2, 2));
        collector.setCharge(5);
        helper.setBlock(new BlockPos(1, 2, 2), ModBlocks.COPPER_CABLE.get());
        helper.setBlock(new BlockPos(2, 2, 2), ModBlocks.COPPER_CABLE.get());
        helper.setBlock(new BlockPos(3, 2, 2), ModBlocks.ARC_LAMP.get());

        BlockPos cable = helper.absolutePos(new BlockPos(1, 2, 2));
        BlockState connected = Block.updateFromNeighbourShapes(level.getBlockState(cable), level, cable);
        helper.assertTrue(connected.getValue(PipeBlock.WEST) && connected.getValue(PipeBlock.EAST) && !connected.getValue(PipeBlock.UP),
                "A cable joins the collector and the next cable, nothing else");

        BlockPos lamp = helper.absolutePos(new BlockPos(3, 2, 2));
        level.getBlockState(lamp).tick(level, lamp, level.getRandom());
        helper.assertBlockProperty(new BlockPos(3, 2, 2), ArcLampBlock.CHARGE, 5);
        helper.assertTrue(collector.getCharge() == 0, "The lamp drew the collector's charge through two cables");

        helper.assertTrue(ChargeNetwork.trace(level, lamp).lossChance() == 0.0F, "Fresh copper loses nothing");
        for (int x = 1; x <= 2; x++) {
            helper.setBlock(new BlockPos(x, 2, 2), ModBlocks.COPPER_CABLE.get().defaultBlockState().setValue(CopperCableBlock.OXIDATION, 3));
        }
        helper.assertTrue(ChargeNetwork.trace(level, lamp).lossChance() == ChargeNetwork.MAX_LOSS, "Fully oxidized cable leaks the most");
        helper.assertTrue(ChargeNetwork.lineLoss(level, cable) == ChargeNetwork.MAX_LOSS, "A cable reads out what its line's machines lose");
        helper.assertTrue(CopperCableBlock.cleanAround(level, cable) == 2, "Lightning cleans bare cable");
        helper.assertBlockProperty(new BlockPos(1, 2, 2), CopperCableBlock.OXIDATION, 0);
        helper.setBlock(new BlockPos(2, 2, 2), ModBlocks.COPPER_CABLE.get().defaultBlockState().setValue(CopperCableBlock.OXIDATION, 3));
        helper.assertTrue(ChargeNetwork.lineLoss(level, cable) == ChargeNetwork.MAX_LOSS / 2.0F, "One weathered cable of two halves the loss");
        helper.assertTrue(ChargeNetwork.lineLoss(level, cable) == ChargeNetwork.trace(level, lamp).lossChance(), "...as the lamp at its end sees it");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void arcFurnaceSmeltsOnCharge(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(CENTER, ModBlocks.ARC_FURNACE.get());
        ArcFurnaceBlockEntity furnace = helper.getBlockEntity(CENTER);
        furnace.getItems().insertItem(ArcFurnaceBlockEntity.INPUT, new ItemStack(Items.RAW_IRON, 2), false);
        helper.assertFalse(furnace.work(level), "No charge, no arc");
        furnace.setCharge(1);
        helper.assertTrue(furnace.work(level), "One charge buys eight sparks");
        helper.assertTrue(furnace.getItems().getStackInSlot(ArcFurnaceBlockEntity.OUTPUT).is(Items.IRON_INGOT), "Raw iron smelts into iron");
        helper.assertTrue(furnace.getSparks() == ArcFurnaceBlockEntity.SPARKS_PER_CHARGE - 1, "Plain smelting costs one spark");

        helper.assertTrue(ArcFurnaceBlockEntity.findSmelt(level, new ItemStack(Items.SAND))
                .map(smelt -> smelt.result().is(ModItems.FULGURITE_GLASS.get()) && smelt.sparks() == 2).orElse(false),
                "The arc turns sand into fulgurite glass, for two sparks");

        BlockPos absolute = helper.absolutePos(CENTER);
        IItemHandler below = level.getCapability(Capabilities.ItemHandler.BLOCK, absolute, Direction.DOWN);
        IItemHandler above = level.getCapability(Capabilities.ItemHandler.BLOCK, absolute, Direction.UP);
        helper.assertTrue(below != null && below.extractItem(0, 64, false).is(Items.IRON_INGOT), "Hoppers take the output from below");
        helper.assertTrue(above != null && above.insertItem(0, new ItemStack(Items.DIRT), false).getCount() == 1,
                "Things that can't be smelted aren't accepted");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void conductiveArrowsFormATripwire(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(new BlockPos(0, 2, 2), Blocks.STONE);
        helper.setBlock(new BlockPos(4, 2, 2), Blocks.STONE);
        ConductiveArrow first = shootInto(helper, new Vec3(1.5, 2.5, 2.5), new Vec3(-1.0, 0.0, 0.0));
        ConductiveArrow second = shootInto(helper, new Vec3(3.5, 2.5, 2.5), new Vec3(1.0, 0.0, 0.0));
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, CENTER);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(first.isStuck() && second.isStuck(), "Both arrows stick in the walls"))
                .thenExecute(() -> {
                    helper.assertTrue(first.findPartner(level) == second, "Two stuck arrows from the same archer link up");
                    helper.assertTrue(first.zapLine(level, second) == 1, "The wire zaps the zombie standing across it");
                    helper.assertTrue(zombie.hasEffect(ModEffects.STATIC_CHARGE), "...and charges it");
                    first.discard();
                    second.discard();
                })
                .thenSucceed();
    }

    private static ConductiveArrow shootInto(GameTestHelper helper, Vec3 from, Vec3 motion) {
        Vec3 start = helper.absoluteVec(from);
        ConductiveArrow arrow = new ConductiveArrow(helper.getLevel(), start.x, start.y, start.z,
                new ItemStack(ModItems.CONDUCTIVE_ARROW.get()), null);
        arrow.setDeltaMovement(motion);
        arrow.setNoGravity(true);
        helper.getLevel().addFreshEntity(arrow);
        return arrow;
    }

    @GameTest(template = PLATFORM)
    public static void arcEelsElectrifyTheWater(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 2, 0), new BlockPos(4, 3, 4))) {
            helper.setBlock(pos, Blocks.WATER);
        }
        ArcEel eel = helper.spawnWithNoFreeWill(ModEntities.ARC_EEL.get(), new BlockPos(1, 2, 1));
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(3, 2, 3));
        helper.startSequence()
                // Entities learn they are in water on their next tick.
                .thenIdle(2)
                .thenExecute(() -> {
                    helper.assertTrue(eel.pulse(helper.getLevel()) == 1, "The eel's pulse reaches the swimming pig");
                    helper.assertTrue(pig.hasEffect(ModEffects.STATIC_CHARGE), "...which is now Static Charged");
                    helper.assertTrue(eel.getBucketItemStack().is(ModItems.ARC_EEL_BUCKET.get()), "Arc eels can be bucketed");
                })
                .thenSucceed();
    }

    @GameTest(template = PLATFORM)
    public static void arcEelsShrugOffElectricity(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ArcEel eel = helper.spawnWithNoFreeWill(ModEntities.ARC_EEL.get(), CENTER);
        float health = eel.getHealth();
        eel.hurt(ModDamageTypes.staticShock(level), 4.0F);
        eel.hurt(ModDamageTypes.staticArc(level, null, null), 4.0F);
        helper.assertTrue(eel.getHealth() == health, "No shock or arc hurts an Arc Eel");
        helper.assertFalse(eel.addEffect(new MobEffectInstance(ModEffects.STATIC_CHARGE, 100)), "Static Charge never takes hold of one");
        helper.assertTrue(eel.hurt(level.damageSources().lightningBolt(), 1.0F) && eel.getHealth() < health, "Real lightning still hurts it");
        eel.discard();
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void tempestMaulFliesAndCallsABarrage(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack maul = new ItemStack(ModItems.TEMPEST_MAUL.get());
        helper.assertTrue(StormCharge.capacity(maul) == TempestMaulItem.BASE_CAPACITY, "The maul holds 12 charge");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 target = helper.absoluteVec(Vec3.atBottomCenterOf(CENTER));
        player.moveTo(target.x, target.y, target.z, 0.0F, -30.0F);
        TempestMaulItem.fly(player, maul);
        helper.assertTrue(Math.abs(player.getDeltaMovement().length() - TempestMaulItem.FLIGHT_SPEED) < 0.01, "Flight carries you along your look");
        helper.assertTrue(player.isAutoSpinAttack(), "...spinning");

        // Caught as they join: a search would miss one that lands past the test's edge, in a chunk that isn't loaded.
        List<LightningBolt> bolts = new ArrayList<>();
        Consumer<EntityJoinLevelEvent> listener = event -> {
            if (event.getEntity() instanceof LightningBolt bolt && bolt.getTags().contains(LightningEvents.ARTIFICIAL_BOLT_TAG)) {
                bolts.add(bolt);
            }
        };
        NeoForge.EVENT_BUS.addListener(EntityJoinLevelEvent.class, listener);
        int called = TempestMaulItem.barrageAt(level, player, target);
        NeoForge.EVENT_BUS.unregister(listener);
        helper.assertTrue(called == 5, "Sky Barrage calls five bolts");
        helper.assertTrue(bolts.size() == 5, "...all of them artificial, not " + bolts.size());
        // Gone before they strike, so nothing outside the test catches fire.
        bolts.forEach(LightningBolt::discard);
        helper.assertFalse(TempestCoreDrops.dropsCore(level), "Tempest Cores only drop during a Tempest");
        helper.assertTrue(level.getRecipeManager().byKey(Stormcatcher.id("tempest_maul")).isPresent(), "The maul is smithed from the hammer");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void shockFenceRepelsMonstersOnly(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(CENTER, ModBlocks.SHOCK_FENCE.get());
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, CENTER.east());
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, CENTER.west());
        helper.assertTrue(ShockFenceBlock.zap(level, helper.absolutePos(CENTER)) == 1, "The fence zaps the zombie against it");
        helper.assertTrue(zombie.hasEffect(ModEffects.STATIC_CHARGE), "...charging it");
        helper.assertFalse(pig.hasEffect(ModEffects.STATIC_CHARGE), "...and leaves the pig alone");
        helper.setBlock(CENTER.north(), Blocks.REDSTONE_BLOCK);
        helper.assertBlockProperty(CENTER, ShockFenceBlock.POWERED, true);
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void scorchedSandAndGlassedSandstone(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.assertTrue(ModBlocks.SCORCHED_SAND.get() instanceof FallingBlock, "Scorched sand falls like sand");
        helper.assertTrue(ArcFurnaceBlockEntity.findSmelt(level, new ItemStack(Items.SANDSTONE))
                .map(smelt -> smelt.result().is(ModItems.GLASSED_SANDSTONE.get())).orElse(false), "The arc glazes sandstone");
        helper.assertTrue(ArcFurnaceBlockEntity.findSmelt(level, new ItemStack(ModItems.SCORCHED_SAND.get()))
                .map(smelt -> smelt.result().is(ModItems.FULGURITE.get())).orElse(false), "...and fuses scorched sand into fulgurite");
        helper.assertTrue(level.getRecipeManager().byKey(Stormcatcher.id("glassed_sandstone_wall_from_glassed_sandstone_stonecutting")).isPresent(),
                "Glassed sandstone cuts into walls");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void raincloudCrownStrikesMarkedFoes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 feet = helper.absoluteVec(Vec3.atBottomCenterOf(new BlockPos(0, 2, 0)));
        player.setPos(feet.x, feet.y, feet.z);
        ItemStack crown = new ItemStack(ModItems.RAINCLOUD_CROWN.get());
        StormCharge.set(crown, 2);
        player.setItemSlot(EquipmentSlot.HEAD, crown);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 2, 3));

        zombie.hurt(level.damageSources().playerAttack(player), 1.0F);
        helper.assertTrue(RaincloudCrownItem.markedTarget(level, player) == zombie, "Hitting the zombie marks it for the cloud");
        float health = zombie.getHealth();
        zombie.invulnerableTime = 0;
        helper.assertTrue(RaincloudCrownItem.strike(level, player, crown, zombie), "The cloud strikes the marked zombie");
        helper.assertTrue(zombie.getHealth() < health && StormCharge.get(crown) == 1, "...for one charge");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void stormAnvilThunderforgesGear(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(CENTER, ModBlocks.STORM_ANVIL.get());
        StormAnvilBlockEntity anvil = helper.getBlockEntity(CENTER);
        anvil.setItem(new ItemStack(Items.IRON_CHESTPLATE));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos absolute = helper.absolutePos(CENTER);
        helper.assertTrue(StormAnvilBlock.strike(level, absolute, level.getBlockState(absolute), player).isEmpty(), "A cold anvil forges nothing");

        helper.startSequence()
                // Points of interest are indexed a tick after the block is placed.
                .thenIdle(2)
                .thenExecute(() -> {
                    helper.assertTrue(StormAnvilBlock.onStrike(level, absolute) == 1, "Lightning nearby makes the anvil glow");
                    Optional<ThunderforgedTraits.Trait> trait = StormAnvilBlock.strike(level, absolute, level.getBlockState(absolute), player);
                    helper.assertTrue(trait.isPresent(), "Struck while glowing, the gear is Thunderforged");
                    ItemStack forged = anvil.getItem();
                    helper.assertTrue(trait.get().id().equals(forged.get(ModDataComponents.THUNDERFORGED.get())), "The trait is recorded");
                    ItemAttributeModifiers modifiers = forged.get(DataComponents.ATTRIBUTE_MODIFIERS);
                    helper.assertTrue(modifiers != null && modifiers.modifiers().stream().anyMatch(entry -> entry.attribute().equals(Attributes.ARMOR)),
                            "The chestplate keeps its armour on top of the trait");
                    helper.assertTrue(ThunderforgedTraits.forge(forged.copy(), level.getRandom()).isEmpty(), "Gear is forged only once");
                })
                .thenSucceed();
    }

    @GameTest(template = PLATFORM)
    public static void stormsWrathPunishesGreed(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (int x = 0; x < 3; x++) {
            helper.setBlock(new BlockPos(x, 2, 0), ModBlocks.STORM_COLLECTOR.get());
        }
        StormsWrath.Cluster cluster = StormsWrath.weigh(level, helper.absolutePos(CENTER));
        helper.assertTrue(cluster.weight() >= 3, "The storm counts the collectors nearby");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 center = helper.absoluteVec(Vec3.atCenterOf(CENTER));
        helper.assertTrue(StormsWrath.unleash(level, player, center, 2) == 2, "The wrath sends Arc Wraiths");
        List<ArcWraith> wraiths = level.getEntitiesOfClass(ArcWraith.class, new AABB(center, center).inflate(4.0, 10.0, 4.0));
        helper.assertTrue(wraiths.size() >= 2, "...down onto the collectors");
        wraiths.forEach(ArcWraith::discard);
        helper.succeed();
    }
}
