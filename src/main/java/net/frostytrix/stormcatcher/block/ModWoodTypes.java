package net.frostytrix.stormcatcher.block;

import net.frostytrix.stormcatcher.Stormcatcher;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;

/**
 * The Thunderstruck wood set. Its {@link BlockSetType} gives doors, trapdoors, buttons and pressure plates their wooden
 * sounds and behaviour; its {@link WoodType} does the same for the fence gate. Both are registered when this class loads,
 * which happens while the blocks that use them are built.
 */
public final class ModWoodTypes {
    public static final BlockSetType THUNDERSTRUCK_SET = BlockSetType.register(new BlockSetType(Stormcatcher.id("thunderstruck").toString()));
    public static final WoodType THUNDERSTRUCK = WoodType.register(new WoodType(Stormcatcher.id("thunderstruck").toString(), THUNDERSTRUCK_SET));

    private ModWoodTypes() {
    }
}
