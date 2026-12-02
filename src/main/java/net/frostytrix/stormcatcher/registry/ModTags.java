package net.frostytrix.stormcatcher.registry;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BannerPattern;

public final class ModTags {
    /** Blocks that lightning fuses into fulgurite. */
    public static final TagKey<Block> FULGURITE_CONVERTIBLE = TagKey.create(Registries.BLOCK, Stormcatcher.id("fulgurite_convertible"));

    /** Crops a lightning strike fertilizes like bone meal. */
    public static final TagKey<Block> STORM_FERTILIZED = TagKey.create(Registries.BLOCK, Stormcatcher.id("storm_fertilized"));

    /** Worn or held, each of these makes its bearer a likelier lightning target during thunderstorms. */
    public static final TagKey<Item> CONDUCTIVE_GEAR = TagKey.create(Registries.ITEM, Stormcatcher.id("conductive_gear"));

    /** Electric damage: Static Charge shocks and every kind of arc. */
    public static final TagKey<DamageType> IS_STATIC = TagKey.create(Registries.DAMAGE_TYPE, Stormcatcher.id("is_static"));

    /** The banner patterns the Thunderbolt Banner Pattern item unlocks in a loom. */
    public static final TagKey<BannerPattern> THUNDERBOLT_PATTERN_ITEM =
            TagKey.create(Registries.BANNER_PATTERN, Stormcatcher.id("pattern_item/thunderbolt"));

    /** Worn, each of these resists Static Charge and offsets one piece of metal gear (leather armour by default). */
    public static final TagKey<Item> INSULATING_GEAR = TagKey.create(Registries.ITEM, Stormcatcher.id("insulating_gear"));

    /**
     * Gear from other mods that lightning should leave alone even though it is mended with an ingot (other mods' metal
     * otherwise counts as conductive; see {@code ConductiveStrikes#isMetal}).
     */
    public static final TagKey<Item> NON_CONDUCTIVE_GEAR = TagKey.create(Registries.ITEM, Stormcatcher.id("non_conductive_gear"));

    /** A roof of these shields everything beneath from lightning and static: a Faraday cage (every copper grate). */
    public static final TagKey<Block> FARADAY_MESH = TagKey.create(Registries.BLOCK, Stormcatcher.id("faraday_mesh"));

    /** Walking on these recharges a Conductor Chestplate through Conductor Boots (every copper block). */
    public static final TagKey<Block> CONDUCTOR_FLOOR = TagKey.create(Registries.BLOCK, Stormcatcher.id("conductor_floor"));

    /** Tree trunks that lightning chars into Thunderstruck Logs. */
    public static final TagKey<Block> CHARS_INTO_THUNDERSTRUCK = TagKey.create(Registries.BLOCK, Stormcatcher.id("chars_into_thunderstruck"));

    /** The four Thunderstruck log and wood items, for the planks recipe. */
    public static final TagKey<Item> THUNDERSTRUCK_LOGS = TagKey.create(Registries.ITEM, Stormcatcher.id("thunderstruck_logs"));

    /** Blocks Copper Cable joins: every machine that holds or burns storm charge. */
    public static final TagKey<Block> CABLE_CONNECTABLE = TagKey.create(Registries.BLOCK, Stormcatcher.id("cable_connectable"));

    /** Walls Magnet Boots climb: iron and other ferrous blocks. */
    public static final TagKey<Block> MAGNETIC = TagKey.create(Registries.BLOCK, Stormcatcher.id("magnetic"));

    /** Metal doors a statically charged player discharges into when touching them. */
    public static final TagKey<Block> STATIC_DISCHARGE = TagKey.create(Registries.BLOCK, Stormcatcher.id("static_discharge"));

    /** What a tuned Strike Compass points at. */
    public static final TagKey<Block> FULGURITE_DEPOSITS = TagKey.create(Registries.BLOCK, Stormcatcher.id("fulgurite_deposits"));

    /** Mountain peaks where any thunderstorm strikes far more often. */
    public static final TagKey<Biome> THUNDERPEAKS = TagKey.create(Registries.BIOME, Stormcatcher.id("thunderpeaks"));

    /** The enchantments a Storm Tome may turn into. */
    public static final TagKey<Enchantment> STORM_TOME_ENCHANTMENTS = TagKey.create(Registries.ENCHANTMENT, Stormcatcher.id("storm_tome"));

    private ModTags() {
    }
}
