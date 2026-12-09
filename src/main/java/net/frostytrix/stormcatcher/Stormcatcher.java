package net.frostytrix.stormcatcher;

import net.frostytrix.stormcatcher.block.ArcLampBlock;
import net.frostytrix.stormcatcher.block.StormArray;
import net.frostytrix.stormcatcher.command.StormcatcherCommand;
import net.frostytrix.stormcatcher.event.GroundingEvents;
import net.frostytrix.stormcatcher.event.LightningEvents;
import net.frostytrix.stormcatcher.event.LightningTransformations;
import net.frostytrix.stormcatcher.event.ModBusEvents;
import net.frostytrix.stormcatcher.event.StaticBees;
import net.frostytrix.stormcatcher.event.StaticSheep;
import net.frostytrix.stormcatcher.event.StormAnimals;
import net.frostytrix.stormcatcher.event.StormBehaviour;
import net.frostytrix.stormcatcher.event.StormRocketEvents;
import net.frostytrix.stormcatcher.event.StormShelter;
import net.frostytrix.stormcatcher.event.TempestCoreDrops;
import net.frostytrix.stormcatcher.event.VillagerEvents;
import net.frostytrix.stormcatcher.event.WoodEvents;
import net.frostytrix.stormcatcher.item.FaradaySuit;
import net.frostytrix.stormcatcher.item.MagnetBootsItem;
import net.frostytrix.stormcatcher.item.RaincloudCrownItem;
import net.frostytrix.stormcatcher.item.StormShieldItem;
import net.frostytrix.stormcatcher.network.ModNetwork;
import net.frostytrix.stormcatcher.progression.LichtenbergMarks;
import net.frostytrix.stormcatcher.registry.ModArmorMaterials;
import net.frostytrix.stormcatcher.registry.ModAttachments;
import net.frostytrix.stormcatcher.registry.ModBlockEntities;
import net.frostytrix.stormcatcher.registry.ModBlocks;
import net.frostytrix.stormcatcher.registry.ModCreativeTabs;
import net.frostytrix.stormcatcher.registry.ModDataComponents;
import net.frostytrix.stormcatcher.registry.ModEffects;
import net.frostytrix.stormcatcher.registry.ModEntities;
import net.frostytrix.stormcatcher.registry.ModFeatures;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.registry.ModMapDecorations;
import net.frostytrix.stormcatcher.registry.ModPoiTypes;
import net.frostytrix.stormcatcher.registry.ModPotions;
import net.frostytrix.stormcatcher.registry.ModRecipes;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.registry.ModStats;
import net.frostytrix.stormcatcher.registry.ModVillagers;
import net.frostytrix.stormcatcher.util.ChargeLeakage;
import net.frostytrix.stormcatcher.weather.AshStorms;
import net.frostytrix.stormcatcher.weather.CloudJump;
import net.frostytrix.stormcatcher.weather.CloudWhales;
import net.frostytrix.stormcatcher.weather.ConductiveStrikes;
import net.frostytrix.stormcatcher.weather.DryStatic;
import net.frostytrix.stormcatcher.weather.Foreshadowing;
import net.frostytrix.stormcatcher.weather.RiptideDash;
import net.frostytrix.stormcatcher.weather.StormFront;
import net.frostytrix.stormcatcher.weather.StormTicker;
import net.frostytrix.stormcatcher.weather.StrikeMaps;
import net.frostytrix.stormcatcher.weather.Updrafts;
import net.frostytrix.stormcatcher.weather.VoidStorms;
import net.frostytrix.stormcatcher.weather.Wind;
import net.frostytrix.stormcatcher.weather.WindEffects;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Common entrypoint. Everything registered here exists on both the physical client and the dedicated server;
 * client-only wiring lives in {@link net.frostytrix.stormcatcher.client.StormcatcherClient}.
 */
@Mod(Stormcatcher.MOD_ID)
public final class Stormcatcher {
    public static final String MOD_ID = "stormcatcher";

    public Stormcatcher(IEventBus modEventBus, ModContainer modContainer) {
        ModDataComponents.DATA_COMPONENTS.register(modEventBus);
        ModBlocks.BLOCKS.register(modEventBus);
        ModArmorMaterials.ARMOR_MATERIALS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITY_TYPES.register(modEventBus);
        ModPoiTypes.POI_TYPES.register(modEventBus);
        ModVillagers.PROFESSIONS.register(modEventBus);
        ModEntities.ENTITY_TYPES.register(modEventBus);
        ModAttachments.ATTACHMENT_TYPES.register(modEventBus);
        ModEffects.MOB_EFFECTS.register(modEventBus);
        ModPotions.POTIONS.register(modEventBus);
        ModSounds.SOUND_EVENTS.register(modEventBus);
        ModRecipes.RECIPE_TYPES.register(modEventBus);
        ModRecipes.RECIPE_SERIALIZERS.register(modEventBus);
        ModCreativeTabs.CREATIVE_TABS.register(modEventBus);
        ModStats.CUSTOM_STATS.register(modEventBus);
        ModFeatures.FEATURES.register(modEventBus);
        ModMapDecorations.MAP_DECORATIONS.register(modEventBus);

        modEventBus.addListener(ModBusEvents::onCommonSetup);
        modEventBus.addListener(ModBusEvents::onEntityAttributeCreation);
        modEventBus.addListener(ModBusEvents::onRegisterSpawnPlacements);
        modEventBus.addListener(ModBusEvents::onBuildCreativeModeTabContents);
        modEventBus.addListener(ModNetwork::onRegisterPayloads);
        modEventBus.addListener(ModBusEvents::onRegisterCapabilities);

        NeoForge.EVENT_BUS.addListener(LightningEvents::onEntityJoinLevel);
        NeoForge.EVENT_BUS.addListener(LightningEvents::onEntityStruckByLightning);
        NeoForge.EVENT_BUS.addListener(LightningEvents::onEntityInvulnerabilityCheck);
        NeoForge.EVENT_BUS.addListener(GroundingEvents::onMobEffectApplicable);
        NeoForge.EVENT_BUS.addListener(GroundingEvents::onLivingIncomingDamage);
        NeoForge.EVENT_BUS.addListener(ModPotions::onRegisterBrewingRecipes);
        NeoForge.EVENT_BUS.addListener(VillagerEvents::onVillagerTrades);
        NeoForge.EVENT_BUS.addListener(VillagerEvents::onWandererTrades);
        NeoForge.EVENT_BUS.addListener(StormTicker::onLevelTick);
        NeoForge.EVENT_BUS.addListener(ConductiveStrikes::onTagsUpdated);
        NeoForge.EVENT_BUS.addListener(StormArray::onBlockPlaced);
        NeoForge.EVENT_BUS.addListener(StormcatcherCommand::onRegisterCommands);
        NeoForge.EVENT_BUS.addListener(CloudJump::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(CloudJump::onRightClickItem);
        NeoForge.EVENT_BUS.addListener(DryStatic::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(DryStatic::onLivingIncomingDamage);
        NeoForge.EVENT_BUS.addListener(ArcLampBlock::onSpawnPositionCheck);
        NeoForge.EVENT_BUS.addListener(StormBehaviour::onPlayerSpawnPhantoms);
        NeoForge.EVENT_BUS.addListener(LichtenbergMarks::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(LichtenbergMarks::onLivingIncomingDamage);
        NeoForge.EVENT_BUS.addListener(LichtenbergMarks::onStartTracking);
        NeoForge.EVENT_BUS.addListener(LichtenbergMarks::onPlayerLoggedIn);
        NeoForge.EVENT_BUS.addListener(LichtenbergMarks::onPlayerRespawn);
        NeoForge.EVENT_BUS.addListener(LichtenbergMarks::onPlayerChangedDimension);
        NeoForge.EVENT_BUS.addListener(RiptideDash::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(FaradaySuit::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(FaradaySuit::onLivingIncomingDamage);
        NeoForge.EVENT_BUS.addListener(StormRocketEvents::onEntityLeaveLevel);
        NeoForge.EVENT_BUS.addListener(WoodEvents::onToolModification);
        NeoForge.EVENT_BUS.addListener(LightningTransformations::onProjectileImpact);
        NeoForge.EVENT_BUS.addListener(Updrafts::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(AshStorms::onLevelTick);
        NeoForge.EVENT_BUS.addListener(TempestCoreDrops::onLivingDrops);
        NeoForge.EVENT_BUS.addListener(RaincloudCrownItem::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(RaincloudCrownItem::onLivingIncomingDamage);
        NeoForge.EVENT_BUS.addListener(Wind::onPlayerLoggedIn);
        NeoForge.EVENT_BUS.addListener(WindEffects::onEntityTick);
        NeoForge.EVENT_BUS.addListener(WindEffects::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(MagnetBootsItem::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(StormShieldItem::onShieldBlock);
        NeoForge.EVENT_BUS.addListener(StormShieldItem::onLivingIncomingDamage);
        NeoForge.EVENT_BUS.addListener(DryStatic::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(StaticBees::onLivingIncomingDamage);
        NeoForge.EVENT_BUS.addListener(StaticBees::onEntityTick);
        NeoForge.EVENT_BUS.addListener(StormAnimals::onEntityTick);
        NeoForge.EVENT_BUS.addListener(ChargeLeakage::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(VoidStorms::onLevelTick);
        NeoForge.EVENT_BUS.addListener(StormShelter::onEntityTick);
        NeoForge.EVENT_BUS.addListener(StormFront::onPlayerLoggedIn);
        NeoForge.EVENT_BUS.addListener(Foreshadowing::onPlayerLoggedIn);
        NeoForge.EVENT_BUS.addListener(Foreshadowing::onPlayerRespawn);
        NeoForge.EVENT_BUS.addListener(Foreshadowing::onPlayerChangedDimension);
        NeoForge.EVENT_BUS.addListener(StaticSheep::onEntityInteract);
        NeoForge.EVENT_BUS.addListener(StaticSheep::onEntityTick);
        NeoForge.EVENT_BUS.addListener(StrikeMaps::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(CloudWhales::onLevelTick);

        modContainer.registerConfig(ModConfig.Type.SERVER, StormcatcherConfig.SPEC);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
