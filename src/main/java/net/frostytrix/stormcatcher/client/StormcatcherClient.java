package net.frostytrix.stormcatcher.client;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.client.model.CloudWhaleModel;
import net.frostytrix.stormcatcher.client.model.FulgurLanceModel;
import net.frostytrix.stormcatcher.client.model.GlasscrabModel;
import net.frostytrix.stormcatcher.client.model.StormWispModel;
import net.frostytrix.stormcatcher.client.model.ThunderheadModel;
import net.frostytrix.stormcatcher.client.renderer.ArcEelRenderer;
import net.frostytrix.stormcatcher.client.renderer.ArcWraithRenderer;
import net.frostytrix.stormcatcher.client.renderer.BallLightningRenderer;
import net.frostytrix.stormcatcher.client.renderer.CloudWhaleRenderer;
import net.frostytrix.stormcatcher.client.renderer.ConductiveArrowRenderer;
import net.frostytrix.stormcatcher.client.renderer.FulgurLanceItemRenderer;
import net.frostytrix.stormcatcher.client.renderer.FulgurLanceRenderer;
import net.frostytrix.stormcatcher.client.renderer.GlasscrabRenderer;
import net.frostytrix.stormcatcher.client.renderer.LichtenbergLayer;
import net.frostytrix.stormcatcher.client.renderer.SparkRenderer;
import net.frostytrix.stormcatcher.client.renderer.StaticMiteRenderer;
import net.frostytrix.stormcatcher.client.renderer.StormAnvilRenderer;
import net.frostytrix.stormcatcher.client.renderer.StormCollectorRenderer;
import net.frostytrix.stormcatcher.client.renderer.StormKiteRenderer;
import net.frostytrix.stormcatcher.client.renderer.StormLightningRenderer;
import net.frostytrix.stormcatcher.client.renderer.StormShieldRenderer;
import net.frostytrix.stormcatcher.client.renderer.StormWispRenderer;
import net.frostytrix.stormcatcher.client.renderer.TempestElementalRenderer;
import net.frostytrix.stormcatcher.client.renderer.TempestEngineRenderer;
import net.frostytrix.stormcatcher.client.renderer.ThrownStormHammerRenderer;
import net.frostytrix.stormcatcher.client.renderer.ThunderheadRenderer;
import net.frostytrix.stormcatcher.client.renderer.WeatherVaneRenderer;
import net.frostytrix.stormcatcher.item.ChargeStorageItem;
import net.frostytrix.stormcatcher.registry.ModBlockEntities;
import net.frostytrix.stormcatcher.registry.ModBlocks;
import net.frostytrix.stormcatcher.registry.ModDataComponents;
import net.frostytrix.stormcatcher.registry.ModEntities;
import net.frostytrix.stormcatcher.registry.ModItems;
import net.frostytrix.stormcatcher.util.StormCharge;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.WindChargeRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.item.ClampedItemPropertyFunction;
import net.minecraft.client.renderer.item.CompassItemPropertyFunction;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/** Client-only entrypoint. This class is never loaded on a dedicated server. */
@Mod(value = Stormcatcher.MOD_ID, dist = Dist.CLIENT)
public final class StormcatcherClient {
    public StormcatcherClient(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modContainer.registerConfig(ModConfig.Type.CLIENT, StormcatcherClientConfig.SPEC);

        modEventBus.addListener(StormcatcherClient::onClientSetup);
        modEventBus.addListener(StormcatcherClient::onRegisterLayerDefinitions);
        modEventBus.addListener(StormcatcherClient::onRegisterRenderers);
        modEventBus.addListener(StormcatcherClient::onRegisterModels);
        modEventBus.addListener(StormcatcherClient::onAddLayers);
        modEventBus.addListener(StormcatcherClient::onRegisterClientExtensions);
        modEventBus.addListener(StormcatcherClient::onRegisterBlockColors);
        modEventBus.addListener(StormcatcherClient::onRegisterGuiLayers);
        modEventBus.addListener(StormcatcherClient::onRegisterItemDecorations);

        NeoForge.EVENT_BUS.addListener(ThunderSoundHandler::onPlaySound);
        NeoForge.EVENT_BUS.addListener(CloudJumpHandler::onClientTick);
        NeoForge.EVENT_BUS.addListener(StormcatcherTooltips::onItemTooltip);
        NeoForge.EVENT_BUS.addListener(GloomHandler::onComputeFogColor);
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        // Drives the "charged" model overrides (0.0 = empty, 1.0 = full) of the hammer and the Leyden Jar.
        ClampedItemPropertyFunction fill = (stack, level, entity, seed) -> StormCharge.fraction(stack);
        event.enqueueWork(() -> {
            ItemProperties.register(ModItems.STORMCALLER_HAMMER.get(), Stormcatcher.id("charge"), fill);
            ItemProperties.register(ModItems.LEYDEN_JAR.get(), Stormcatcher.id("charge"), fill);
            ItemProperties.register(ModItems.TEMPEST_MAUL.get(), Stormcatcher.id("charge"), fill);
            // The vanilla shield's "blocking" property, so the Storm Shield's model raises it the same way.
            ItemProperties.register(ModItems.STORM_SHIELD.get(), ResourceLocation.withDefaultNamespace("blocking"),
                    (stack, level, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F);
            // The vanilla trident's "throwing" property, so the held lance rises the same way while winding up a throw.
            ItemProperties.register(ModItems.FULGUR_LANCE.get(), ResourceLocation.withDefaultNamespace("throwing"),
                    (stack, level, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F);
            // Same "angle" property as the vanilla compass, so the 32 needle frames work the same way.
            ItemProperties.register(ModItems.STRIKE_COMPASS.get(), ResourceLocation.withDefaultNamespace("angle"),
                    new CompassItemPropertyFunction((level, stack, entity) -> stack.get(ModDataComponents.STRIKE_TARGET.get())));
        });
    }

    private static void onRegisterLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(ModModelLayers.STORM_WISP, StormWispModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.THUNDERHEAD, ThunderheadModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.GLASSCRAB, GlasscrabModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.CLOUD_WHALE, CloudWhaleModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.FULGUR_LANCE, FulgurLanceModel::createLayer);
    }

    private static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.STORM_WISP.get(), StormWispRenderer::new);
        event.registerEntityRenderer(ModEntities.SPARK.get(), SparkRenderer::new);
        event.registerEntityRenderer(ModEntities.BALL_LIGHTNING.get(), BallLightningRenderer::new);
        event.registerEntityRenderer(ModEntities.STATIC_BOLT.get(), context -> new ThrownItemRenderer<>(context, 1.0F, true));
        event.registerEntityRenderer(ModEntities.BOTTLED_LIGHTNING.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(ModEntities.STORM_KITE.get(), StormKiteRenderer::new);
        event.registerEntityRenderer(ModEntities.ARC_WRAITH.get(), ArcWraithRenderer::new);
        event.registerEntityRenderer(ModEntities.THUNDERHEAD.get(), ThunderheadRenderer::new);
        event.registerEntityRenderer(ModEntities.STATIC_MITE.get(), StaticMiteRenderer::new);
        event.registerEntityRenderer(ModEntities.GLASSCRAB.get(), GlasscrabRenderer::new);
        event.registerEntityRenderer(ModEntities.ARC_EEL.get(), ArcEelRenderer::new);
        event.registerEntityRenderer(ModEntities.CONDUCTIVE_ARROW.get(), ConductiveArrowRenderer::new);
        event.registerEntityRenderer(ModEntities.FULGUR_LANCE.get(), FulgurLanceRenderer::new);
        event.registerEntityRenderer(ModEntities.STORM_HAMMER.get(), ThrownStormHammerRenderer::new);
        event.registerEntityRenderer(ModEntities.TEMPEST_ELEMENTAL.get(), TempestElementalRenderer::new);
        event.registerEntityRenderer(ModEntities.CLOUD_WHALE.get(), CloudWhaleRenderer::new);
        // Lightning that falls in the End is drawn violet; everywhere else it is the vanilla bolt.
        event.registerEntityRenderer(EntityType.LIGHTNING_BOLT, StormLightningRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.STORM_ANVIL.get(), StormAnvilRenderer::new);
        event.registerEntityRenderer(ModEntities.HAILSTONE.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(ModEntities.THUNDER_CHARGE.get(), WindChargeRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.STORM_COLLECTOR.get(), StormCollectorRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.WEATHER_VANE.get(), WeatherVaneRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.TEMPEST_ENGINE.get(), TempestEngineRenderer::new);
    }

    /** Models no block or item names, which the game wouldn't load on its own. */
    private static void onRegisterModels(ModelEvent.RegisterAdditional event) {
        event.register(WeatherVaneRenderer.ARROW);
    }

    /**
     * Items drawn by their own renderers: the Storm Shield (the vanilla shield model with its own skin) and the held Fulgur
     * Lance (its 3D model, like a held trident).
     */
    private static void onRegisterClientExtensions(RegisterClientExtensionsEvent event) {
        StormShieldRenderer shieldRenderer = new StormShieldRenderer();
        event.registerItem(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return shieldRenderer;
            }
        }, ModItems.STORM_SHIELD.get());
        FulgurLanceItemRenderer lanceRenderer = new FulgurLanceItemRenderer();
        event.registerItem(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return lanceRenderer;
            }
        }, ModItems.FULGUR_LANCE.get());
    }

    /** Every item that holds storm charge shows it as a bar (see {@link ChargeBarDecorator}). */
    private static void onRegisterItemDecorations(RegisterItemDecorationsEvent event) {
        ChargeBarDecorator chargeBar = new ChargeBarDecorator();
        for (var item : ModItems.ITEMS.getEntries()) {
            if (item.get() instanceof ChargeStorageItem) {
                event.register(item.get(), chargeBar);
            }
        }
    }

    /** The Conductor Helmet's strike-risk readout, drawn over everything else. */
    private static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(StrikeRiskHud.ID, StrikeRiskHud::render);
    }

    /** The Rain Condenser's water takes the biome's water colour, like a cauldron's. */
    private static void onRegisterBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tintIndex) -> level != null && pos != null ? BiomeColors.getAverageWaterColor(level, pos) : -1,
                ModBlocks.RAIN_CONDENSER.get());
    }

    /** Lichtenberg scars on both player models (wide and slim arms). */
    private static void onAddLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new LichtenbergLayer(renderer));
            }
        }
    }
}
