package net.frostytrix.stormcatcher.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** What machines a little narrower than a full block have in common. */
final class MachineShapes {
    /** Lets levers, buttons and torches hold on to a machine's sides as if they were full; nothing stands on its top. */
    static final VoxelShape STURDY_SIDES = Shapes.join(Shapes.block(), Block.box(1.0, 1.0, 1.0, 15.0, 16.0, 15.0), BooleanOp.ONLY_FIRST);

    private MachineShapes() {
    }
}
