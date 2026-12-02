package net.frostytrix.stormcatcher.registry;

import com.google.common.collect.ImmutableSet;
import java.util.Set;
import net.frostytrix.stormcatcher.Stormcatcher;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Points of interest, the same index vanilla keeps for lightning rods. They let a strike find the Grounding Rods,
 * Lightning Detectors and budding fulgurite around it without scanning blocks; NeoForge maps the block states to these
 * types on register, and worldgen-placed blocks are indexed when their chunk loads.
 */
public final class ModPoiTypes {
    public static final DeferredRegister<PoiType> POI_TYPES = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, Stormcatcher.MOD_ID);

    public static final DeferredHolder<PoiType, PoiType> GROUNDING_ROD = POI_TYPES.register("grounding_rod",
            () -> new PoiType(allStates(ModBlocks.GROUNDING_ROD.get()), 0, 1));

    public static final DeferredHolder<PoiType, PoiType> LIGHTNING_DETECTOR = POI_TYPES.register("lightning_detector",
            () -> new PoiType(allStates(ModBlocks.LIGHTNING_DETECTOR.get()), 0, 1));

    public static final DeferredHolder<PoiType, PoiType> BUDDING_FULGURITE = POI_TYPES.register("budding_fulgurite",
            () -> new PoiType(allStates(ModBlocks.BUDDING_FULGURITE.get()), 0, 1));

    /** The Meteorologist's job site; listed in {@code #minecraft:acquirable_job_site} so jobless villagers seek it. */
    public static final DeferredHolder<PoiType, PoiType> METEOROLOGIST = POI_TYPES.register("meteorologist",
            () -> new PoiType(allStates(ModBlocks.STORM_BAROMETER.get()), 1, 1));

    public static final DeferredHolder<PoiType, PoiType> ARC_LAMP = POI_TYPES.register("arc_lamp",
            () -> new PoiType(allStates(ModBlocks.ARC_LAMP.get()), 0, 1));

    public static final DeferredHolder<PoiType, PoiType> STORM_ANVIL = POI_TYPES.register("storm_anvil",
            () -> new PoiType(allStates(ModBlocks.STORM_ANVIL.get()), 0, 1));

    private static Set<BlockState> allStates(Block block) {
        return ImmutableSet.copyOf(block.getStateDefinition().getPossibleStates());
    }

    private ModPoiTypes() {
    }
}
