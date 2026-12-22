package net.frostytrix.stormcatcher.event;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.frostytrix.stormcatcher.StormcatcherConfig;
import net.frostytrix.stormcatcher.block.BuddingFulguriteBlock;
import net.frostytrix.stormcatcher.block.CopperCableBlock;
import net.frostytrix.stormcatcher.block.ElectrifiedCauldronBlock;
import net.frostytrix.stormcatcher.block.FulguriteGlassBlock;
import net.frostytrix.stormcatcher.block.GroundingRodBlock;
import net.frostytrix.stormcatcher.block.LightningDetectorBlock;
import net.frostytrix.stormcatcher.block.StormAnvilBlock;
import net.frostytrix.stormcatcher.block.StormTilledSoilBlock;
import net.frostytrix.stormcatcher.block.entity.StormCollectorBlockEntity;
import net.frostytrix.stormcatcher.entity.BallLightning;
import net.frostytrix.stormcatcher.entity.ThrownFulgurLance;
import net.frostytrix.stormcatcher.item.FaradaySuit;
import net.frostytrix.stormcatcher.item.StormcallerHammerItem;
import net.frostytrix.stormcatcher.progression.LichtenbergMarks;
import net.frostytrix.stormcatcher.progression.StormAdvancements;
import net.frostytrix.stormcatcher.recipe.LightningTransmutation;
import net.frostytrix.stormcatcher.registry.ModBlocks;
import net.frostytrix.stormcatcher.registry.ModEnchantments;
import net.frostytrix.stormcatcher.registry.ModEntities;
import net.frostytrix.stormcatcher.registry.ModSounds;
import net.frostytrix.stormcatcher.registry.ModTags;
import net.frostytrix.stormcatcher.util.StormArcs;
import net.frostytrix.stormcatcher.util.StormCharge;
import net.frostytrix.stormcatcher.weather.FaradayCage;
import net.frostytrix.stormcatcher.weather.LichtenbergScorch;
import net.frostytrix.stormcatcher.weather.LightningCharring;
import net.frostytrix.stormcatcher.weather.StormFront;
import net.frostytrix.stormcatcher.weather.StormTier;
import net.frostytrix.stormcatcher.weather.StrikeLog;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityInvulnerabilityCheckEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityStruckByLightningEvent;

/** Game-bus handlers for everything lightning touches: fulgurite, transmutation, collectors and lightning-proof gear. */
public final class LightningEvents {
    /** Purely visual bolts a Storm Collector draws onto itself; they have no further effect. */
    public static final String COSMETIC_BOLT_TAG = Stormcatcher.MOD_ID + ".cosmetic";
    /** Bolts made from stored charge (Bottled Lightning, the hammer). They fuse fulgurite but never pay charge back. */
    public static final String ARTIFICIAL_BOLT_TAG = Stormcatcher.MOD_ID + ".artificial";
    /** Natural bolts that already chose their target (a Storm Kite's); Grounding Rods leave them alone. */
    public static final String DIRECTED_BOLT_TAG = Stormcatcher.MOD_ID + ".directed";
    /** Chance that sand a strike grazed but didn't fuse turns to Scorched Sand. */
    private static final double SCORCH_CHANCE = 0.5;

    private LightningEvents() {
    }

    /**
     * "Natural" lightning is the sky's own: not made from stored charge (artificial tag) and not called down by a
     * player (Channeling, Thunderous). Only natural lightning pays out charge or works natural-only transmutations,
     * which keeps charge from being farmed out of thin air.
     */
    public static boolean isNatural(LightningBolt bolt) {
        return !bolt.getTags().contains(ARTIFICIAL_BOLT_TAG) && bolt.getCause() == null;
    }

    /**
     * A bolt keeps hitting everything near it for as long as it flashes (four to eight hits), and only records what it
     * hit after each tick. True only for the first of those hits, so payouts and random rolls happen once per bolt.
     */
    public static boolean isFirstHit(LightningBolt bolt, Entity entity) {
        return bolt.getHitEntities().noneMatch(hit -> hit == entity);
    }

    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() || !(event.getEntity() instanceof LightningBolt bolt) || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        boolean cosmetic = bolt.getTags().contains(COSMETIC_BOLT_TAG);
        boolean natural = isNatural(bolt);
        if (natural && !cosmetic && !bolt.getTags().contains(DIRECTED_BOLT_TAG)) {
            if (GroundingRodBlock.intercept(level, bolt)) {
                event.setCanceled(true);
                return;
            }
            ThrownFulgurLance.attract(level, bolt);
        }

        // Same point vanilla uses for lightning rods and copper de-oxidation.
        BlockPos strikePos = BlockPos.containing(bolt.position().subtract(0.0, 1.0E-6, 0.0));
        // Detectors and Strike Compasses react to anything that looks like lightning, cosmetic bolts included.
        LightningDetectorBlock.onStrike(level, strikePos);
        StrikeLog.record(level, strikePos);
        FulguriteGlassBlock.flickerAround(level, strikePos);
        if (cosmetic) {
            return;
        }
        formFulgurite(level, strikePos);
        LightningTransmutation.transmuteAround(level, bolt, natural);
        BuddingFulguriteBlock.chargeGeodes(level, strikePos);
        fertilizeCrops(level, strikePos);
        StormTilledSoilBlock.tillAround(level, strikePos);
        if (StormcatcherConfig.CHAR_TREES.get()) {
            LightningCharring.charAround(level, strikePos);
        }
        CopperCableBlock.cleanAround(level, strikePos);
        if (StormcatcherConfig.SCORCH_MARKS.get()) {
            LichtenbergScorch.scorch(level, strikePos);
        }
        StormBehaviour.spookHorses(level, strikePos);
        if (natural) {
            StormAnvilBlock.onStrike(level, strikePos);
            chargeNearbyCollectors(level, strikePos);
            ElectrifiedCauldronBlock.electrifyAround(level, strikePos);
            maybeLeaveBallLightning(level, bolt);
        }
    }

    /** Lightning fixes nitrogen: crops around a strike get a free dose of bone meal. */
    private static void fertilizeCrops(ServerLevel level, BlockPos strikePos) {
        int radius = StormcatcherConfig.CROP_RADIUS.get();
        double chance = StormcatcherConfig.CROP_GROWTH_CHANCE.get();
        if (radius <= 0 || chance <= 0.0) {
            return;
        }
        RandomSource random = level.getRandom();
        for (BlockPos pos : BlockPos.betweenClosed(strikePos.offset(-radius, -2, -radius), strikePos.offset(radius, 2, radius))) {
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (state.is(ModTags.STORM_FERTILIZED) && state.getBlock() instanceof BonemealableBlock crop
                    && crop.isValidBonemealTarget(level, pos, state) && random.nextDouble() < chance) {
                BlockPos cropPos = pos.immutable();
                crop.performBonemeal(level, random, cropPos, state);
                level.levelEvent(LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH, cropPos, 15);
            }
        }
    }

    /** The most violent storms sometimes leave a drifting orb of Ball Lightning where they strike. */
    private static void maybeLeaveBallLightning(ServerLevel level, LightningBolt bolt) {
        if (!StormFront.tier(level).atLeast(StormTier.SUPERCELL)
                || level.getRandom().nextDouble() >= StormcatcherConfig.BALL_LIGHTNING_CHANCE.get()) {
            return;
        }
        BallLightning ball = ModEntities.BALL_LIGHTNING.get().create(level);
        if (ball != null) {
            ball.moveTo(bolt.getX(), bolt.getY() + 1.5, bolt.getZ(), level.getRandom().nextFloat() * 360.0F, 0.0F);
            ball.setStormBorn(true);
            level.addFreshEntity(ball);
        }
    }

    /**
     * Fuses sand around a strike into fulgurite, in a rough downward cone: real fulgurites are glass tubes that follow
     * the current into the ground.
     */
    private static void formFulgurite(ServerLevel level, BlockPos strikePos) {
        int radius = StormcatcherConfig.FULGURITE_RADIUS.get();
        double baseChance = StormcatcherConfig.FULGURITE_CHANCE.get();
        int depth = radius * 2 + 1;
        RandomSource random = level.getRandom();
        BlockState fulgurite = ModBlocks.FULGURITE.get().defaultBlockState();
        int formed = 0;

        for (BlockPos pos : BlockPos.betweenClosed(strikePos.offset(-radius, -depth, -radius), strikePos.offset(radius, 0, radius))) {
            if (!level.isLoaded(pos) || !level.getBlockState(pos).is(ModTags.FULGURITE_CONVERTIBLE)) {
                continue;
            }
            double chance;
            if (pos.equals(strikePos)) {
                chance = 1.0;
            } else {
                double horizontal = Math.sqrt(Math.pow(pos.getX() - strikePos.getX(), 2) + Math.pow(pos.getZ() - strikePos.getZ(), 2));
                double below = strikePos.getY() - pos.getY();
                // Narrower the deeper it goes.
                double reach = (radius + 1.0) * (1.0 - below / (depth + 1.0));
                double falloff = 1.0 - horizontal / (reach + 0.5);
                chance = horizontal > reach ? 0.0 : baseChance * falloff * falloff;
            }
            if (chance > 0.0 && random.nextDouble() < chance) {
                level.setBlockAndUpdate(pos, fulgurite);
                formed++;
            } else if (chance > 0.0 && level.getBlockState(pos).is(BlockTags.SAND) && random.nextDouble() < SCORCH_CHANCE) {
                // What the current only grazed is left blackened.
                level.setBlockAndUpdate(pos, ModBlocks.SCORCHED_SAND.get().defaultBlockState());
            }
        }

        if (formed > 0) {
            level.playSound(null, strikePos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.5F, 0.6F);
            StormArcs.burst(level, Vec3.atCenterOf(strikePos.above()), 8 + formed * 2, 0.6);
        }
    }

    private static void chargeNearbyCollectors(ServerLevel level, BlockPos strikePos) {
        int radius = StormcatcherConfig.COLLECTOR_STRIKE_RADIUS.get();
        for (BlockPos pos : BlockPos.betweenClosed(strikePos.offset(-radius, -radius, -radius), strikePos.offset(radius, radius, radius))) {
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof StormCollectorBlockEntity collector) {
                collector.receiveStrike(level);
            }
        }
    }

    /**
     * Shelter and lightning-proof gear: a Faraday cage roof, a held Stormcaller Hammer, a Thunderous main-hand weapon, a
     * Conductivity chestplate, a full Faraday Suit or three Lichtenberg Marks cancel the strike. Natural lightning then pays out, once per bolt: it fills the hammer,
     * Conductivity banks charge in the player's Leyden Jars, and the survivor may earn a Lichtenberg Mark. Freshly
     * transmuted items are also spared.
     */
    public static void onEntityStruckByLightning(EntityStruckByLightningEvent event) {
        LightningBolt bolt = event.getLightning();
        boolean firstHit = isFirstHit(bolt, event.getEntity());
        if (firstHit && event.getEntity() instanceof Player struck && !struck.level().isClientSide) {
            StormAdvancements.onStruck(struck);
        }
        if (LightningTransformations.apply(event, firstHit)) {
            return;
        }
        if (event.getEntity() instanceof ItemEntity item) {
            if (LightningTransmutation.isProtected(item)) {
                event.setCanceled(true);
            }
            return;
        }
        if (!(event.getEntity() instanceof LivingEntity living)) {
            return;
        }
        if (FaradayCage.isShielded(living)) {
            event.setCanceled(true);
            return;
        }
        ItemStack hammer = findHeldHammer(living);
        int conductivity = ModEnchantments.level(living.getItemBySlot(EquipmentSlot.CHEST), ModEnchantments.CONDUCTIVITY);
        boolean thunderous = ModEnchantments.level(living.getMainHandItem(), ModEnchantments.THUNDEROUS) > 0;
        boolean suit = FaradaySuit.isWearingFullSet(living);
        if (hammer.isEmpty() && conductivity == 0 && !thunderous && !suit && !LichtenbergMarks.isLightningProof(living)) {
            return;
        }
        event.setCanceled(true);
        smotherFire(living);

        if (!(living instanceof Player player) || !(player.level() instanceof ServerLevel level) || !isNatural(bolt) || !firstHit) {
            return;
        }

        boolean absorbed = false;
        if (!hammer.isEmpty() && StormCharge.space(hammer) > 0) {
            StormCharge.set(hammer, StormCharge.capacity(hammer));
            player.displayClientMessage(Component.translatable("item.stormcatcher.stormcaller_hammer.absorbed").withStyle(ChatFormatting.YELLOW), true);
            absorbed = true;
        }
        if (conductivity > 0) {
            int stored = StormCharge.storeInJars(player, conductivity + 1);
            if (stored > 0) {
                player.displayClientMessage(Component.translatable("enchantment.stormcatcher.conductivity.absorbed", stored)
                        .withStyle(ChatFormatting.AQUA), true);
                absorbed = true;
            }
        }
        if (suit) {
            int stored = FaradaySuit.absorbStrike(player);
            if (stored > 0) {
                player.displayClientMessage(Component.translatable("item.stormcatcher.conductor_armor.absorbed", stored)
                        .withStyle(ChatFormatting.AQUA), true);
                absorbed = true;
            }
        }
        if (absorbed) {
            level.playSound(null, player.blockPosition(), ModSounds.STORM_COLLECTOR_CHARGE.get(), SoundSource.PLAYERS, 1.0F, 1.2F);
            StormArcs.burst(level, player.position().add(0.0, 1.0, 0.0), 40, 0.6);
        }
        // Last, so its action-bar message wins over the absorption one.
        LichtenbergMarks.onProtectedStrike(level, player);
    }

    /** Whoever lightning can't hurt doesn't burn in the fire it lights under them either; no rain puts it out in a desert. */
    private static void smotherFire(LivingEntity living) {
        boolean lit = false;
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(living.getBoundingBox().getMinPosition()),
                BlockPos.containing(living.getBoundingBox().getMaxPosition()))) {
            if (living.level().getBlockState(pos).is(Blocks.FIRE)) {
                living.level().removeBlock(pos, false);
                lit = true;
            }
        }
        if (lit) {
            living.clearFire();
        }
    }

    /** Transmuted items survive the fire their own strike starts, until it burns out. */
    public static void onEntityInvulnerabilityCheck(EntityInvulnerabilityCheckEvent event) {
        if (event.getEntity() instanceof ItemEntity item && LightningTransmutation.isProtected(item)
                && (event.getSource().is(DamageTypeTags.IS_FIRE) || event.getSource().is(DamageTypeTags.IS_LIGHTNING))) {
            event.setInvulnerable(true);
        }
    }

    private static ItemStack findHeldHammer(LivingEntity entity) {
        if (entity.getMainHandItem().getItem() instanceof StormcallerHammerItem) {
            return entity.getMainHandItem();
        }
        if (entity.getOffhandItem().getItem() instanceof StormcallerHammerItem) {
            return entity.getOffhandItem();
        }
        return ItemStack.EMPTY;
    }
}
