package net.frostytrix.stormcatcher.gametest;

import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.CENTER;
import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.PLATFORM;
import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.strike;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.block.LightningDetectorBlock;
import net.frostytrix.stormcatcher.block.entity.StormCollectorBlockEntity;
import net.frostytrix.stormcatcher.event.LightningEvents;
import net.frostytrix.stormcatcher.registry.ModBlocks;
import net.frostytrix.stormcatcher.registry.ModEffects;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Static Charge 2.0, the Grounding Rod and the Lightning Detector. Grounding Rod tests run in batches of their own:
 * a rod intercepts natural strikes for many blocks around, which would disturb any other lightning test running
 * alongside. They also remove their rod before passing, so no rod outlives its batch.
 */
@GameTestHolder(Stormcatcher.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StaticAndGroundingGameTests {
    private StaticAndGroundingGameTests() {
    }

    @GameTest(template = PLATFORM)
    public static void staticChargeStacksThenOverloads(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, CENTER);
        for (int stack = 0; stack <= StormArcs.MAX_STATIC_AMPLIFIER; stack++) {
            StormArcs.charge(level, zombie, null, StormArcs.STATIC_CHARGE_DURATION);
        }
        MobEffectInstance effect = zombie.getEffect(ModEffects.STATIC_CHARGE);
        helper.assertTrue(effect != null && effect.getAmplifier() == StormArcs.MAX_STATIC_AMPLIFIER, "Three stacks should reach Static Charge III");

        float healthBefore = zombie.getHealth();
        StormArcs.charge(level, zombie, null, StormArcs.STATIC_CHARGE_DURATION);
        helper.assertFalse(zombie.hasEffect(ModEffects.STATIC_CHARGE), "A fourth stack overloads and consumes the charge");
        helper.assertTrue(zombie.getHealth() < healthBefore, "The overload should hurt");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void staticChargeConductsThroughWater(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(1, 2, 1, 3, 2, 3)) {
            helper.setBlock(pos, Blocks.WATER);
        }
        Zombie source = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 2, 2));
        Zombie bystander = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 2, 2));

        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(source.isInWater() && bystander.isInWater(), "Both zombies should be swimming"))
                .thenExecute(() -> {
                    float healthBefore = bystander.getHealth();
                    ModEffects.STATIC_CHARGE.value().applyEffectTick(source, 0);
                    helper.assertTrue(bystander.getHealth() < healthBefore, "Static should conduct through the water");
                })
                .thenSucceed();
    }

    @GameTest(template = PLATFORM)
    public static void lightningDetectorPulsesOnStrike(GameTestHelper helper) {
        helper.setBlock(CENTER, ModBlocks.LIGHTNING_DETECTOR.get());
        helper.startSequence()
                // Points of interest are indexed a tick after the block is placed.
                .thenIdle(2)
                .thenExecute(() -> strike(helper, new BlockPos(0, 2, 0), LightningEvents.ARTIFICIAL_BOLT_TAG))
                .thenExecute(() -> helper.assertBlockProperty(CENTER, LightningDetectorBlock.POWER, power -> power > 0,
                        "A strike nearby should power the detector"))
                .thenWaitUntil(() -> helper.assertBlockProperty(CENTER, LightningDetectorBlock.POWER, 0))
                .thenSucceed();
    }

    @GameTest(template = PLATFORM, batch = "grounding_strike")
    public static void groundingRodInterceptsNaturalLightning(GameTestHelper helper) {
        BlockPos rod = CENTER.above();
        helper.setBlock(CENTER, ModBlocks.STORM_COLLECTOR.get());
        helper.setBlock(rod, ModBlocks.GROUNDING_ROD.get());

        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> {
                    LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(helper.getLevel());
                    helper.assertTrue(bolt != null, "Could not create a lightning bolt");
                    bolt.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(new BlockPos(0, 2, 0))));
                    bolt.setVisualOnly(true);
                    helper.assertFalse(helper.getLevel().addFreshEntity(bolt), "The rod should cancel a natural bolt in range");

                    StormCollectorBlockEntity collector = helper.getBlockEntity(CENTER);
                    int expected = StormcatcherConfig.COLLECTOR_CHARGE_PER_STRIKE.get();
                    helper.assertTrue(collector.getCharge() == expected, "The rod should route the strike into the collector beneath it");
                })
                .thenExecute(() -> helper.destroyBlock(rod))
                .thenSucceed();
    }

    @GameTest(template = PLATFORM, batch = "grounding_drain")
    public static void groundingRodDrainsStaticCharge(GameTestHelper helper) {
        helper.setBlock(CENTER, ModBlocks.GROUNDING_ROD.get());
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 2, 0));
        zombie.addEffect(new MobEffectInstance(ModEffects.STATIC_CHARGE, 400, 1));

        helper.startSequence()
                .thenWaitUntil(() -> helper.assertFalse(zombie.hasEffect(ModEffects.STATIC_CHARGE), "The rod should drain Static Charge"))
                .thenExecute(() -> helper.destroyBlock(CENTER))
                .thenSucceed();
    }
}
