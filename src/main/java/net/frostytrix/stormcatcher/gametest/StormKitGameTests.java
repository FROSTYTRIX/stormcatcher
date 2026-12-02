package net.frostytrix.stormcatcher.gametest;

import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.CENTER;
import static net.frostytrix.stormcatcher.gametest.StormcatcherGameTests.PLATFORM;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.block.ElectrifiedDoorBlock;
import net.frostytrix.stormcatcher.block.LeydenJarBlock;
import net.frostytrix.stormcatcher.block.entity.LeydenJarBlockEntity;
import net.frostytrix.stormcatcher.item.MagnetBootsItem;
import net.frostytrix.stormcatcher.item.StormShieldItem;
import net.frostytrix.stormcatcher.item.StormcallerHammerItem;
import net.frostytrix.stormcatcher.item.StormglassSpyglassItem;
import net.frostytrix.stormcatcher.registry.ModAttachments;
import net.frostytrix.stormcatcher.registry.ModBlocks;
import net.frostytrix.stormcatcher.registry.ModEffects;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.util.ChargeLeakage;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.frostytrix.stormcatcher.util.StormCharge;
import net.frostytrix.stormcatcher.weather.ConductiveStrikes;
import net.frostytrix.stormcatcher.weather.DryStatic;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.armortrim.ArmorTrim;
import net.minecraft.world.item.armortrim.TrimMaterial;
import net.minecraft.world.item.armortrim.TrimPattern;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The Storm Shield, Magnet and Grounding Boots, the Stormglass Spyglass, Static Gloves, Leyden Jars set down as blocks,
 * the Electrified Copper Door, the fulgurite tiles and pillar, the trims, Magnetite and charge leakage.
 */
@GameTestHolder(Stormcatcher.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StormKitGameTests {
    private StormKitGameTests() {
    }

    @GameTest(template = PLATFORM)
    public static void stormShieldParriesAndBashes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack shield = new ItemStack(ModItems.STORM_SHIELD.get());
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, CENTER);
        helper.assertTrue(StormShieldItem.parry(level, player, shield, zombie), "A timely block parries");
        helper.assertTrue(StormCharge.get(shield) == 1 && zombie.hasEffect(ModEffects.STATIC_CHARGE), "...soaking up a charge and arcing back");
        helper.assertFalse(StormShieldItem.parry(level, player, shield, zombie), "Parries can't be chained within a second");

        StormCharge.set(shield, 3);
        float damage = StormShieldItem.bash(level, player, shield, zombie, 5.0F);
        helper.assertTrue(damage == 5.0F + 3 * StormShieldItem.BASH_DAMAGE_PER_CHARGE && StormCharge.get(shield) == 0,
                "A Discharge Bash spends every charge for +2 damage each");
        helper.assertTrue(StormShieldItem.bash(level, player, shield, zombie, 5.0F) == 5.0F, "An empty shield bashes like any other");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void magnetBootsClimbIronWalls(GameTestHelper helper) {
        helper.setBlock(new BlockPos(2, 2, 3), Blocks.IRON_BLOCK);
        helper.setBlock(new BlockPos(2, 3, 3), Blocks.IRON_BLOCK);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 feet = helper.absoluteVec(new Vec3(2.5, 2.0, 2.65));
        player.setPos(feet.x, feet.y, feet.z);
        helper.assertTrue(MagnetBootsItem.touchingMagneticWall(player), "The player is against the iron wall");
        helper.assertFalse(MagnetBootsItem.wearing(player), "...but has no magnet boots yet");
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.MAGNET_BOOTS.get()));
        helper.assertTrue(MagnetBootsItem.wearing(player), "Now they do");

        player.horizontalCollision = true;
        MagnetBootsItem.climb(player);
        helper.assertTrue(player.getDeltaMovement().y == MagnetBootsItem.CLIMB_SPEED, "Pushing into the wall walks up it");
        player.setShiftKeyDown(true);
        player.setDeltaMovement(0.0, -0.5, 0.0);
        MagnetBootsItem.climb(player);
        helper.assertTrue(player.getDeltaMovement().y == 0.0, "Sneaking clings in place");

        helper.setBlock(new BlockPos(2, 2, 3), Blocks.STONE);
        helper.setBlock(new BlockPos(2, 3, 3), Blocks.STONE);
        helper.assertFalse(MagnetBootsItem.touchingMagneticWall(player), "Stone isn't magnetic");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void groundingBootsGround(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, CENTER);
        zombie.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.GROUNDING_BOOTS.get()));
        helper.assertTrue(ConductiveStrikes.isGrounded(zombie), "Grounding Boots ground their wearer");
        helper.assertTrue(ConductiveStrikes.insulation(zombie) == 1, "...and insulate like leather");
        StormArcs.charge(level, zombie, null, StormArcs.STATIC_CHARGE_DURATION);
        helper.assertFalse(zombie.hasEffect(ModEffects.STATIC_CHARGE), "Static Charge can't take hold");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void stormglassSpyglassPaintsTargets(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(4, 2, 4));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 feet = helper.absoluteVec(new Vec3(0.5, 2.0, 0.5));
        player.setPos(feet.x, feet.y, feet.z);
        player.lookAt(EntityAnchorArgument.Anchor.EYES, zombie.getEyePosition());
        helper.assertTrue(StormglassSpyglassItem.scan(level, player) == zombie, "Looking through the glass paints the zombie");
        helper.assertTrue(StormglassSpyglassItem.painted(level, player) == zombie && zombie.hasEffect(MobEffects.GLOWING),
                "...which glows");
        Vec3 strike = StormcallerHammerItem.strikeTarget(level, player, 1.0);
        helper.assertTrue(strike != null && strike.equals(zombie.position()), "The hammer's lightning finds it beyond its own reach");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void staticGlovesHarvestDryStatic(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack gloves = new ItemStack(ModItems.STATIC_GLOVES.get());
        player.setItemInHand(InteractionHand.OFF_HAND, gloves);
        player.setData(ModAttachments.STATIC_BUILDUP, DryStatic.THRESHOLD);
        DryStatic.tick(level, player);
        helper.assertTrue(StormCharge.get(gloves) == 1 && player.getData(ModAttachments.STATIC_BUILDUP) == 0,
                "The gloves soak up a full crackle as one charge");

        helper.setBlock(CENTER, Blocks.IRON_TRAPDOOR);
        BlockPos knob = helper.absolutePos(CENTER);
        player.setData(ModAttachments.STATIC_BUILDUP, DryStatic.THRESHOLD);
        helper.assertTrue(DryStatic.touch(level, player, knob) && StormCharge.get(gloves) == 2, "Gloved, touching iron is safe");
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        player.setData(ModAttachments.STATIC_BUILDUP, DryStatic.THRESHOLD);
        float health = player.getHealth();
        helper.assertTrue(DryStatic.touch(level, player, knob) && player.getHealth() < health, "Bare-handed, the static zaps you");
        helper.assertFalse(DryStatic.touch(level, player, knob), "...and then it's gone");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void leydenJarsSetDownAsABlock(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        ItemStack first = new ItemStack(ModItems.LEYDEN_JAR.get());
        StormCharge.set(first, 10);
        player.setItemInHand(InteractionHand.MAIN_HAND, first);
        BlockPos floor = helper.absolutePos(new BlockPos(2, 1, 2));
        UseOnContext onFloor = new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(floor).add(0.0, 0.5, 0.0), Direction.UP, floor, false));
        helper.assertTrue(first.getItem().useOn(onFloor).consumesAction(), "Sneak-use on the floor sets the jar down");
        helper.assertBlockPresent(ModBlocks.LEYDEN_JAR.get(), CENTER);
        helper.assertTrue(first.isEmpty(), "...out of the hand");

        ItemStack second = new ItemStack(ModItems.LEYDEN_JAR.get());
        StormCharge.set(second, 6);
        player.setItemInHand(InteractionHand.MAIN_HAND, second);
        BlockPos jarsPos = helper.absolutePos(CENTER);
        UseOnContext onJars = new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(jarsPos), Direction.UP, jarsPos, false));
        helper.assertTrue(second.getItem().useOn(onJars).consumesAction(), "...and another beside it");
        helper.assertBlockProperty(CENTER, LeydenJarBlock.JARS, 2);
        LeydenJarBlockEntity jars = helper.getBlockEntity(CENTER);
        helper.assertTrue(jars.getCharge() == 16 && jars.getCapacity() == 32, "Together they hold their charge");
        helper.assertTrue(jars.extractCharge(10) == 10 && jars.getCharge() == 6, "Machines draw from them");
        ItemStack taken = jars.removeJar();
        helper.assertTrue(taken.is(ModItems.LEYDEN_JAR.get()) && StormCharge.get(taken) == 0 && jars.jarCount() == 1,
                "The last jar comes back first, drained first");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void electrifiedDoorShocksMonsters(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(CENTER, ModBlocks.ELECTRIFIED_COPPER_DOOR.get().defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        helper.setBlock(CENTER.above(), ModBlocks.ELECTRIFIED_COPPER_DOOR.get().defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        helper.setBlock(CENTER.north(), Blocks.REDSTONE_BLOCK);
        helper.assertBlockProperty(CENTER, DoorBlock.POWERED, true);
        helper.assertBlockProperty(CENTER, DoorBlock.OPEN, false);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, CENTER.east());
        helper.assertTrue(ElectrifiedDoorBlock.zap(level, helper.absolutePos(CENTER)) == 1, "Powered, the door shocks the zombie at it");
        helper.assertTrue(zombie.hasEffect(ModEffects.STATIC_CHARGE), "...charging it");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void fulguriteTilesAndPillar(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (String recipe : new String[] {"fulgurite_tiles", "fulgurite_pillar", "fulgurite_tile_wall_from_fulgurite_tiles_stonecutting",
                "fulgurite_tiles_from_polished_fulgurite_stonecutting"}) {
            helper.assertTrue(level.getRecipeManager().byKey(Stormcatcher.id(recipe)).isPresent(), "Missing recipe " + recipe);
        }
        helper.setBlock(CENTER, ModBlocks.FULGURITE_PILLAR.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        helper.assertBlockProperty(CENTER, RotatedPillarBlock.AXIS, Direction.Axis.X);
        helper.assertTrue(new ItemStack(ModItems.FULGURITE_TILE_STAIRS.get()).is(ItemTags.STAIRS), "Tile stairs are stairs");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void fulguriteTrimsAndTheStormPattern(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ResourceKey<TrimMaterial> fulgurite = ResourceKey.create(Registries.TRIM_MATERIAL, Stormcatcher.id("fulgurite"));
        ResourceKey<TrimPattern> storm = ResourceKey.create(Registries.TRIM_PATTERN, Stormcatcher.id("storm"));
        Holder<TrimMaterial> material = level.registryAccess().registryOrThrow(Registries.TRIM_MATERIAL).getHolderOrThrow(fulgurite);
        Holder<TrimPattern> pattern = level.registryAccess().registryOrThrow(Registries.TRIM_PATTERN).getHolderOrThrow(storm);
        helper.assertTrue(new ItemStack(ModItems.FULGURITE_SHARD.get()).is(ItemTags.TRIM_MATERIALS), "Fulgurite shards trim armour");
        helper.assertTrue(new ItemStack(ModItems.STORM_ARMOR_TRIM_SMITHING_TEMPLATE.get()).is(ItemTags.TRIM_TEMPLATES), "The Storm template is a trim");
        ItemStack chestplate = new ItemStack(Items.IRON_CHESTPLATE);
        chestplate.set(DataComponents.TRIM, new ArmorTrim(material, pattern));
        ArmorTrim trim = chestplate.get(DataComponents.TRIM);
        helper.assertTrue(trim != null && trim.material().is(fulgurite) && trim.pattern().is(storm), "Armour takes the trim");
        helper.assertTrue(level.getRecipeManager().byKey(Stormcatcher.id("storm_armor_trim_smithing_template_smithing_trim")).isPresent(),
                "The smithing table knows the pattern");
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void chargeLeaksWhileStored(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack hammer = new ItemStack(ModItems.STORMCALLER_HAMMER.get());
        StormCharge.set(hammer, 5);
        helper.assertTrue(ChargeLeakage.settle(hammer, 10 * ChargeLeakage.DAY) == 0, "A first look only stamps the day");
        helper.assertTrue(ChargeLeakage.settle(hammer, 13 * ChargeLeakage.DAY + 5) == 2 && StormCharge.get(hammer) == 3,
                "Two whole days in a chest cost two charge");
        helper.assertTrue(ChargeLeakage.settle(hammer, 13 * ChargeLeakage.DAY + 500) == 0, "...and nothing more the same day");
        helper.assertFalse(ChargeLeakage.leaks(new ItemStack(ModItems.LEYDEN_JAR.get())), "Leyden Jars are insulated");
        helper.assertTrue(level.getRecipeManager().byKey(Stormcatcher.id("transmutation/magnetite")).isPresent(),
                "Lightning magnetizes iron into magnetite");
        helper.succeed();
    }
}
