package net.frostytrix.stormcatcher.gametest;

import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.CENTER;
import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.PLATFORM;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.block.StormCollectorBlock;
import net.frostytrix.stormcatcher.block.entity.StormCollectorBlockEntity;
import net.frostytrix.stormcatcher.entity.StormKite;
import net.frostytrix.stormcatcher.registry.ModBlocks;
import net.frostytrix.stormcatcher.weather.ConductiveStrikes;
import net.frostytrix.stormcatcher.weather.DryStorms;
import net.frostytrix.stormcatcher.weather.Hazards;
import net.frostytrix.stormcatcher.weather.StormSchedule;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerAdvancementManager;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.PrimaryLevelData;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Storms that come more often, kites that call them, metal that crackles before lightning finds it, difficulty. */
@GameTestHolder(Stormcatcher.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StormWeatherGameTests {
    /** Advancements in data/stormcatcher/advancement, outside recipes/. */
    private static final int ADVANCEMENTS = 27;

    private StormWeatherGameTests() {
    }

    @GameTest(template = PLATFORM)
    public static void clearSpellsCanEndInThunder(GameTestHelper helper) {
        StormSchedule.Plan storm = StormSchedule.plan(100_000, 0.3, 0.5, 0.5);
        helper.assertTrue(storm.clearTicks() == 50_000, "Clear spells shrink by the configured scale");
        helper.assertTrue(storm.thunderstorm(), "A roll under the chance makes the next rain a thunderstorm");
        StormSchedule.Plan rain = StormSchedule.plan(100_000, 0.7, 1.0, 0.5);
        helper.assertTrue(rain.clearTicks() == 100_000 && !rain.thunderstorm(), "...and a roll over it leaves plain rain");
        helper.assertFalse(StormSchedule.plan(100_000, 0.0, 1.0, 0.0).thunderstorm(), "A chance of 0 leaves vanilla's weather alone");
        helper.assertTrue(StormSchedule.plan(1, 0.5, 0.1, 0.5).clearTicks() == 1, "A clear spell never drops to nothing");
        helper.succeed();
    }

    /** Every advancement loads, and every one leads back to the root, so the tree reads as one guide. */
    @GameTest(template = PLATFORM)
    public static void advancementTreeLoads(GameTestHelper helper) {
        ServerAdvancementManager advancements = helper.getLevel().getServer().getAdvancements();
        AdvancementHolder root = advancements.get(Stormcatcher.id("root"));
        helper.assertTrue(root != null, "The root advancement loads");
        int count = 0;
        for (AdvancementHolder holder : advancements.getAllAdvancements()) {
            ResourceLocation id = holder.id();
            if (!id.getNamespace().equals(Stormcatcher.MOD_ID) || id.getPath().startsWith("recipes/")) {
                continue;
            }
            count++;
            AdvancementHolder step = holder;
            for (int depth = 0; step.value().parent().isPresent() && depth < 16; depth++) {
                step = advancements.get(step.value().parent().get());
                helper.assertTrue(step != null, id + " has a parent that doesn't exist");
            }
            helper.assertTrue(step.id().equals(root.id()), id + " should lead back to the root");
        }
        helper.assertTrue(count == ADVANCEMENTS, "Expected " + ADVANCEMENTS + " advancements, found " + count);
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void stormHazardsScaleWithDifficulty(GameTestHelper helper) {
        helper.assertTrue(Hazards.scale(Difficulty.PEACEFUL) == 0.0F, "Peaceful: no lightning seeks you, hail doesn't hurt");
        helper.assertTrue(Hazards.scale(Difficulty.EASY) < Hazards.scale(Difficulty.NORMAL), "Easy is gentler");
        helper.assertTrue(Hazards.scale(Difficulty.NORMAL) == 1.0F, "Normal plays as configured");
        helper.assertTrue(Hazards.scale(Difficulty.HARD) > 1.0F, "Hard is harsher");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void otherModsMetalCountsAsConductive(GameTestHelper helper) {
        helper.assertTrue(ConductiveStrikes.mendedWithIngot(Items.IRON_SWORD), "Iron gear is mended with an ingot");
        helper.assertTrue(ConductiveStrikes.mendedWithIngot(Items.GOLDEN_HELMET), "...so is gold");
        helper.assertFalse(ConductiveStrikes.mendedWithIngot(Items.DIAMOND_CHESTPLATE), "Diamond is not an ingot");
        helper.assertFalse(ConductiveStrikes.mendedWithIngot(Items.LEATHER_BOOTS), "Neither is leather");
        helper.assertTrue(ConductiveStrikes.mendedWithIngot(Items.NETHERITE_SWORD), "Netherite is mended with an ingot...");
        helper.assertFalse(ConductiveStrikes.isMetal(new ItemStack(Items.NETHERITE_SWORD)),
                "...but vanilla gear only counts through the tag, and netherite isn't in it");
        helper.assertTrue(ConductiveStrikes.isMetal(new ItemStack(Items.IRON_SWORD)), "Tagged gear is metal");
        helper.succeed();
    }

    /**
     * Own batch: it changes the global weather. Sky access lifts the barrier ceiling so the rain reaches the player.
     * Without a helmet, the strike announces itself, follows its target, and fizzles if they are out of the rain.
     */
    @GameTest(template = PLATFORM, batch = "metal_crackle", skyAccess = true)
    public static void metalCracklesBeforeLightningFindsItsWearer(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        try {
            Vec3 start = helper.absoluteVec(Vec3.atBottomCenterOf(CENTER).add(0.0, 1.0, 0.0));
            player.moveTo(start.x, start.y, start.z);
            helper.assertTrue(ConductiveStrikes.scheduleSeekingStrike(level, player), "The metal starts to crackle");
            helper.assertFalse(ConductiveStrikes.scheduleSeekingStrike(level, player), "One strike at a time");
            for (int tick = 0; tick < ConductiveStrikes.TELL_TICKS; tick++) {
                ConductiveStrikes.tickPending(level);
            }
            AABB around = player.getBoundingBox().inflate(2.0);
            helper.assertTrue(ConductiveStrikes.pendingStrikes(level) == 0 && level.getEntitiesOfClass(LightningBolt.class, around).isEmpty(),
                    "Out of the rain, the strike fizzles");

            level.setWeatherParameters(0, 6000, true, true);
            level.setRainLevel(1.0F);
            level.setThunderLevel(1.0F);
            helper.assertTrue(ConductiveStrikes.scheduleSeekingStrike(level, player), "In the storm the metal crackles again");
            player.moveTo(start.x + 2.0, start.y, start.z);
            for (int tick = 0; tick < ConductiveStrikes.TELL_TICKS; tick++) {
                ConductiveStrikes.tickPending(level);
            }
            AABB moved = new AABB(player.blockPosition()).inflate(0.5);
            helper.assertTrue(!level.getEntitiesOfClass(LightningBolt.class, moved).isEmpty(), "...and the bolt finds the player where they went");
            helper.succeed();
        } finally {
            level.setWeatherParameters(6000, 0, false, false);
            level.setRainLevel(0.0F);
            level.setThunderLevel(0.0F);
        }
    }

    /** Own batch: it turns the weather cycle on and changes the global weather. */
    @GameTest(template = PLATFORM, batch = "kite_storm", timeoutTicks = 200)
    public static void kiteCallsTheThunderIn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerLevelData weather = level.getServer().getWorldData().overworldData();
        GameRules.BooleanValue cycle = level.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE);
        boolean wasCycling = cycle.get();
        cycle.set(true, level.getServer());
        level.setWeatherParameters(0, 6000, true, false);
        level.setRainLevel(1.0F);
        StormKite kite = new StormKite(level, helper.makeMockPlayer(GameType.SURVIVAL));
        Runnable restore = () -> {
            level.setWeatherParameters(6000, 0, false, false);
            level.setRainLevel(0.0F);
            cycle.set(wasCycling, level.getServer());
        };
        helper.startSequence()
                .thenExecuteFor(5, () -> StormSchedule.kiteFlying(level, kite))
                .thenExecute(() -> {
                    if (!StormSchedule.isSeeding(level) || weather.getThunderTime() > StormSchedule.seedTicks()
                            || weather.getRainTime() <= weather.getThunderTime()) {
                        restore.run();
                        helper.fail("A kite in the rain should call the thunder in within a minute, and the rain should hold until then");
                    }
                })
                .thenIdle(StormSchedule.KITE_GRACE_TICKS + 2)
                .thenExecute(() -> {
                    boolean cancelled = !StormSchedule.isSeeding(level) && weather.getThunderTime() > StormSchedule.seedTicks();
                    restore.run();
                    helper.assertTrue(cancelled, "With the kite down, the thunder goes back to its own time");
                })
                .thenSucceed();
    }

    /** Every recipe made at a vanilla station shows up in the recipe book at some point. */
    @GameTest(template = PLATFORM)
    public static void everyRecipeCanBeUnlocked(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        Set<ResourceLocation> unlocked = new HashSet<>();
        for (AdvancementHolder holder : server.getAdvancements().getAllAdvancements()) {
            unlocked.addAll(holder.value().rewards().recipes());
        }
        List<ResourceLocation> missing = new ArrayList<>();
        for (RecipeHolder<?> recipe : server.getRecipeManager().getRecipes()) {
            ResourceLocation type = BuiltInRegistries.RECIPE_TYPE.getKey(recipe.value().getType());
            if (recipe.id().getNamespace().equals(Stormcatcher.MOD_ID) && type != null && type.getNamespace().equals("minecraft")
                    && !recipe.value().isSpecial() && !unlocked.contains(recipe.id())) {
                missing.add(recipe.id());
            }
        }
        helper.assertTrue(missing.isEmpty(), "No advancement unlocks " + missing);
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void firstStormComesEarly(GameTestHelper helper) {
        PrimaryLevelData weather = (PrimaryLevelData) helper.getLevel().getServer().getWorldData().overworldData();
        int rain = weather.getRainTime();
        int thunder = weather.getThunderTime();
        boolean thundering = weather.isThundering();
        StormSchedule.planFirstStorm(weather, helper.getLevel().getRandom());
        boolean together = weather.getRainTime() == weather.getThunderTime();
        int due = weather.getRainTime();
        weather.setRainTime(rain);
        weather.setThunderTime(thunder);
        weather.setThundering(thundering);
        helper.assertTrue(together, "The first rain brings thunder");
        helper.assertTrue(due >= StormSchedule.FIRST_STORM_MIN && due <= StormSchedule.FIRST_STORM_MAX, "...30 to 45 minutes in");
        helper.succeed();
    }

    /** Own batch: it changes the global weather, and the biome under the test. */
    @GameTest(template = PLATFORM, batch = "dry_storm", skyAccess = true)
    public static void dryStormsReachTheDesert(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));
        BlockPos rod = new BlockPos(4, 2, 4);
        Holder<Biome> before = level.getBiome(pos);
        Holder<Biome> desert = level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.DESERT);
        BlockPos from = pos.offset(-12, -8, -12);
        BlockPos to = pos.offset(12, 12, 12);
        FillBiomeCommand.fill(level, from, to, desert);
        try {
            helper.setBlock(new BlockPos(2, 2, 2), ModBlocks.STORM_COLLECTOR.get());
            StormCollectorBlockEntity collector = helper.getBlockEntity(new BlockPos(2, 2, 2));
            helper.assertTrue("dry_storms".equals(StormCollectorBlock.problem(level, pos.above())), "The collector says why rain won't fill it");

            level.setWeatherParameters(0, 6000, true, false);
            level.setRainLevel(1.0F);
            for (int i = 0; i < 20000; i++) {
                StormCollectorBlockEntity.serverTick(level, pos, collector.getBlockState(), collector);
            }
            helper.assertTrue(collector.getCharge() == 0, "Rain elsewhere gives a desert collector nothing");

            level.setWeatherParameters(0, 6000, true, true);
            level.setThunderLevel(1.0F);
            helper.assertFalse(level.isRainingAt(pos.above()), "It doesn't rain in a desert");
            helper.assertTrue(DryStorms.reaches(level, pos.above()), "...but the storm reaches it");
            for (int i = 0; i < 20000 && collector.getCharge() == 0; i++) {
                StormCollectorBlockEntity.serverTick(level, pos, collector.getBlockState(), collector);
            }
            helper.assertTrue(collector.getCharge() > 0, "Thunderstorms charge it");

            helper.setBlock(rod, Blocks.LIGHTNING_ROD);
            AABB around = new AABB(pos).inflate(130.0);
            level.getEntitiesOfClass(LightningBolt.class, around).forEach(LightningBolt::discard);
            helper.assertTrue(DryStorms.strike(level, pos), "Bolts of its own fall there");
            List<LightningBolt> bolts = level.getEntitiesOfClass(LightningBolt.class, around);
            helper.assertTrue(bolts.size() == 1 && level.getBlockState(bolts.get(0).blockPosition().below()).is(Blocks.LIGHTNING_ROD),
                    "...and Lightning Rods catch them");
        } finally {
            level.setWeatherParameters(6000, 0, false, false);
            level.setRainLevel(0.0F);
            level.setThunderLevel(0.0F);
            FillBiomeCommand.fill(level, from, to, before);
        }
        helper.succeed();
    }
}
