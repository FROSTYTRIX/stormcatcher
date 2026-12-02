package net.frostytrix.stormcatcher.event;

import net.frostytrix.stormcatcher.registry.ModBlocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.event.level.BlockEvent;

/** Thunderstruck wood behaves like vanilla wood: axes strip it, and it burns like oak. */
public final class WoodEvents {
    private WoodEvents() {
    }

    public static void onToolModification(BlockEvent.BlockToolModificationEvent event) {
        if (event.getItemAbility() != ItemAbilities.AXE_STRIP) {
            return;
        }
        BlockState stripped = stripped(event.getState());
        if (stripped != null) {
            event.setFinalState(stripped);
        }
    }

    /** The stripped version of a Thunderstruck log or wood (same axis), or null for anything else. */
    public static BlockState stripped(BlockState state) {
        Block target = null;
        if (state.is(ModBlocks.THUNDERSTRUCK_LOG.get())) {
            target = ModBlocks.STRIPPED_THUNDERSTRUCK_LOG.get();
        } else if (state.is(ModBlocks.THUNDERSTRUCK_WOOD.get())) {
            target = ModBlocks.STRIPPED_THUNDERSTRUCK_WOOD.get();
        }
        return target == null ? null : target.defaultBlockState().setValue(RotatedPillarBlock.AXIS, state.getValue(RotatedPillarBlock.AXIS));
    }

    /** Vanilla oak's flammability, set on the main thread during common setup. */
    public static void registerFlammability() {
        FireBlock fire = (FireBlock) Blocks.FIRE;
        for (Block log : new Block[] {ModBlocks.THUNDERSTRUCK_LOG.get(), ModBlocks.THUNDERSTRUCK_WOOD.get(),
                ModBlocks.STRIPPED_THUNDERSTRUCK_LOG.get(), ModBlocks.STRIPPED_THUNDERSTRUCK_WOOD.get()}) {
            fire.setFlammable(log, 5, 5);
        }
        for (Block wood : new Block[] {ModBlocks.THUNDERSTRUCK_PLANKS.get(), ModBlocks.THUNDERSTRUCK_STAIRS.get(), ModBlocks.THUNDERSTRUCK_SLAB.get(),
                ModBlocks.THUNDERSTRUCK_FENCE.get(), ModBlocks.THUNDERSTRUCK_FENCE_GATE.get()}) {
            fire.setFlammable(wood, 5, 20);
        }
        // Static Wool burns like any wool.
        fire.setFlammable(ModBlocks.STATIC_WOOL.get(), 30, 60);
    }
}
