package net.frostytrix.stormcatcher.client;

import net.frostytrix.stormcatcher.util.StormCharge;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.IItemDecorator;

/**
 * The storm charge bar of every item that holds charge, drawn in inventories exactly like a durability bar but in storm
 * cyan, and always shown, so an empty Leyden Jar reads as empty. It sits where the durability bar goes; on gear that also
 * wears out (hammers, the maul, the pickaxe, the shield, the chestplate) it moves up a row while the durability bar shows,
 * so both can be read at once.
 */
public final class ChargeBarDecorator implements IItemDecorator {
    public static final int COLOR = 0x7FDBFF;
    /** Vanilla's durability bar size and place (13 pixels from the slot's third column), so the two line up. */
    private static final int WIDTH = 13;

    @Override
    public boolean render(GuiGraphics graphics, Font font, ItemStack stack, int xOffset, int yOffset) {
        if (StormCharge.capacity(stack) <= 0) {
            return false;
        }
        int left = xOffset + 2;
        int top = yOffset + (stack.isBarVisible() ? 11 : 13);
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, 200.0F);
        graphics.fill(RenderType.guiOverlay(), left, top, left + WIDTH, top + 2, 0xFF000000);
        graphics.fill(RenderType.guiOverlay(), left, top, left + Math.round(WIDTH * StormCharge.fraction(stack)), top + 1, COLOR | 0xFF000000);
        graphics.pose().popPose();
        return false;
    }
}
