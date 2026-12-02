package net.frostytrix.stormcatcher.registry;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.util.StormCharge;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Stormcatcher.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> STORMCATCHER = CREATIVE_TABS.register("stormcatcher",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.stormcatcher"))
                    .withTabsBefore(CreativeModeTabs.SPAWN_EGGS)
                    .icon(() -> new ItemStack(ModItems.BOTTLED_LIGHTNING.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.FULGURITE.get());
                        output.accept(ModItems.POLISHED_FULGURITE.get());
                        output.accept(ModItems.POLISHED_FULGURITE_STAIRS.get());
                        output.accept(ModItems.POLISHED_FULGURITE_SLAB.get());
                        output.accept(ModItems.POLISHED_FULGURITE_WALL.get());
                        output.accept(ModItems.FULGURITE_BRICKS.get());
                        output.accept(ModItems.FULGURITE_BRICK_STAIRS.get());
                        output.accept(ModItems.FULGURITE_BRICK_SLAB.get());
                        output.accept(ModItems.FULGURITE_BRICK_WALL.get());
                        output.accept(ModItems.CHISELED_FULGURITE.get());
                        output.accept(ModItems.FULGURITE_TILES.get());
                        output.accept(ModItems.FULGURITE_TILE_STAIRS.get());
                        output.accept(ModItems.FULGURITE_TILE_SLAB.get());
                        output.accept(ModItems.FULGURITE_TILE_WALL.get());
                        output.accept(ModItems.FULGURITE_PILLAR.get());
                        output.accept(ModItems.FULGURITE_GLASS.get());
                        output.accept(ModItems.FULGURITE_GLASS_PANE.get());
                        output.accept(ModItems.BUDDING_FULGURITE.get());
                        output.accept(ModItems.FULGURITE_BUD.get());
                        output.accept(ModItems.FULGURITE_CLUSTER.get());
                        output.accept(ModItems.STORM_COLLECTOR.get());
                        output.accept(ModItems.STORM_BAROMETER.get());
                        output.accept(ModItems.GROUNDING_ROD.get());
                        output.accept(ModItems.LIGHTNING_DETECTOR.get());
                        output.accept(ModItems.ARC_LAMP.get());
                        output.accept(ModItems.TESLA_COIL.get());
                        output.accept(ModItems.CAPACITOR_BANK.get());
                        output.accept(ModItems.VAN_DE_GRAAFF_GENERATOR.get());
                        output.accept(ModItems.STORM_TRANSFORMER.get());
                        output.accept(ModItems.COPPER_CABLE.get());
                        output.accept(ModItems.ARC_FURNACE.get());
                        output.accept(ModItems.SHOCK_FENCE.get());
                        output.accept(ModItems.STORM_ANVIL.get());
                        output.accept(ModItems.WEATHER_VANE.get());
                        output.accept(ModItems.AEOLIAN_TURBINE.get());
                        output.accept(ModItems.RAIN_CONDENSER.get());
                        output.accept(ModItems.ELECTRIFIED_COPPER_DOOR.get());
                        output.accept(ModItems.TEMPEST_ENGINE.get());
                        output.accept(ModItems.ELECTRIFIED_COPPER_TRAPDOOR.get());
                        output.accept(ModItems.TREADMILL.get());
                        output.accept(ModItems.SPARK_GAP.get());
                        output.accept(ModItems.BOLT_BEACON.get());
                        output.accept(ModItems.TUNING_FORK.get());
                        output.accept(ModItems.IONIZED_CAPACITOR.get());
                        output.accept(ModItems.TESLA_TOWER.get());
                        output.accept(ModItems.TESLA_RECEIVER.get());
                        output.accept(ModItems.ELECTRO_FISHING_SNARE.get());
                        output.accept(ModItems.FULGURITE_LENS.get());
                        output.accept(ModItems.PLASMA_GLOBE.get());
                        output.accept(ModItems.NIMBUS.get());
                        output.accept(ModItems.STORM_TILLED_SOIL.get());
                        output.accept(ModItems.SCORCHED_GRASS.get());
                        output.accept(ModItems.SCORCHED_STONE.get());
                        output.accept(ModItems.SCORCHED_SAND.get());
                        output.accept(ModItems.GLASSED_SANDSTONE.get());
                        output.accept(ModItems.GLASSED_SANDSTONE_STAIRS.get());
                        output.accept(ModItems.GLASSED_SANDSTONE_SLAB.get());
                        output.accept(ModItems.GLASSED_SANDSTONE_WALL.get());
                        output.accept(ModItems.THUNDERSTRUCK_LOG.get());
                        output.accept(ModItems.THUNDERSTRUCK_WOOD.get());
                        output.accept(ModItems.STRIPPED_THUNDERSTRUCK_LOG.get());
                        output.accept(ModItems.STRIPPED_THUNDERSTRUCK_WOOD.get());
                        output.accept(ModItems.THUNDERSTRUCK_PLANKS.get());
                        output.accept(ModItems.THUNDERSTRUCK_STAIRS.get());
                        output.accept(ModItems.THUNDERSTRUCK_SLAB.get());
                        output.accept(ModItems.THUNDERSTRUCK_FENCE.get());
                        output.accept(ModItems.THUNDERSTRUCK_FENCE_GATE.get());
                        output.accept(ModItems.THUNDERSTRUCK_DOOR.get());
                        output.accept(ModItems.THUNDERSTRUCK_TRAPDOOR.get());
                        output.accept(ModItems.THUNDERSTRUCK_BUTTON.get());
                        output.accept(ModItems.THUNDERSTRUCK_PRESSURE_PLATE.get());
                        output.accept(ModItems.FULGURITE_SHARD.get());
                        output.accept(ModItems.STATIC_ESSENCE.get());
                        output.accept(ModItems.CHARGED_COPPER_INGOT.get());
                        output.accept(ModItems.BOTTLED_LIGHTNING.get());
                        output.accept(ModItems.THUNDER_CHARGE.get());
                        output.accept(ModItems.HAILSTONE.get());
                        output.accept(ModItems.BALL_LIGHTNING_JAR.get());
                        output.accept(ModItems.ELECTROMAGNET.get());
                        output.accept(fullyCharged(new ItemStack(ModItems.ELECTROMAGNET.get())));
                        output.accept(ModItems.CONDUCTIVE_ARROW.get());
                        output.accept(ModItems.RAINCLOUD_CROWN.get());
                        output.accept(fullyCharged(new ItemStack(ModItems.RAINCLOUD_CROWN.get())));
                        output.accept(ModItems.TEMPEST_CORE.get());
                        output.accept(ModItems.TEMPEST_MAUL.get());
                        output.accept(fullyCharged(new ItemStack(ModItems.TEMPEST_MAUL.get())));
                        output.accept(ModItems.ARC_EEL_BUCKET.get());
                        output.accept(ModItems.MAGNETITE.get());
                        output.accept(ModItems.GALVANIZED_IRON_INGOT.get());
                        output.accept(ModItems.STATIC_TOME.get());
                        output.accept(ModItems.STORM_TOME.get());
                        output.accept(ModItems.PLASMA_CORE.get());
                        output.accept(ModItems.STORM_CHART.get());
                        output.accept(ModItems.STATIC_WOOL.get());
                        output.accept(ModItems.FULGUR_LANCE.get());
                        output.accept(ModItems.STORM_SHIELD.get());
                        output.accept(fullyCharged(new ItemStack(ModItems.STORM_SHIELD.get())));
                        output.accept(ModItems.STORMGLASS_SPYGLASS.get());
                        output.accept(ModItems.STATIC_GLOVES.get());
                        output.accept(ModItems.MAGNET_BOOTS.get());
                        output.accept(ModItems.GROUNDING_BOOTS.get());
                        output.accept(ModItems.STORM_ARMOR_TRIM_SMITHING_TEMPLATE.get());
                        output.accept(ModItems.TESLA_GAUNTLET.get());
                        output.accept(fullyCharged(new ItemStack(ModItems.TESLA_GAUNTLET.get())));
                        output.accept(ModItems.CONDUCTOR_HELMET.get());
                        output.accept(ModItems.CONDUCTOR_CHESTPLATE.get());
                        output.accept(fullyCharged(new ItemStack(ModItems.CONDUCTOR_CHESTPLATE.get())));
                        output.accept(ModItems.CONDUCTOR_LEGGINGS.get());
                        output.accept(ModItems.CONDUCTOR_BOOTS.get());
                        output.accept(ModItems.GALVANIC_PICKAXE.get());
                        output.accept(fullyCharged(new ItemStack(ModItems.GALVANIC_PICKAXE.get())));
                        output.accept(ModItems.STORM_KITE.get());
                        output.accept(ModItems.STRIKE_COMPASS.get());
                        output.accept(ModItems.CLOUD_IN_A_BOTTLE.get());
                        output.accept(ModItems.THUNDERBOLT_BANNER_PATTERN.get());
                        output.accept(ModItems.LEYDEN_JAR.get());
                        output.accept(fullyCharged(new ItemStack(ModItems.LEYDEN_JAR.get())));
                        output.accept(ModItems.STORMCALLER_HAMMER.get());
                        output.accept(fullyCharged(new ItemStack(ModItems.STORMCALLER_HAMMER.get())));
                        output.accept(ModItems.STORM_WISP_SPAWN_EGG.get());
                        output.accept(ModItems.SPARK_SPAWN_EGG.get());
                        output.accept(ModItems.BALL_LIGHTNING_SPAWN_EGG.get());
                        output.accept(ModItems.ARC_WRAITH_SPAWN_EGG.get());
                        output.accept(ModItems.THUNDERHEAD_SPAWN_EGG.get());
                        output.accept(ModItems.STATIC_MITE_SPAWN_EGG.get());
                        output.accept(ModItems.GLASSCRAB_SPAWN_EGG.get());
                        output.accept(ModItems.ARC_EEL_SPAWN_EGG.get());
                        output.accept(ModItems.TEMPEST_ELEMENTAL_SPAWN_EGG.get());
                        output.accept(ModItems.CLOUD_WHALE_SPAWN_EGG.get());
                    })
                    .build());

    private static ItemStack fullyCharged(ItemStack stack) {
        StormCharge.set(stack, StormCharge.capacity(stack));
        return stack;
    }

    private ModCreativeTabs() {
    }
}
