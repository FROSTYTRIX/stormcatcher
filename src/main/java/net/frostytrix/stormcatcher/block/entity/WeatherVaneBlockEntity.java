package net.frostytrix.stormcatcher.block.entity;

import net.frostytrix.stormcatcher.block.WeatherVaneBlock;
import net.frostytrix.stormcatcher.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Swings a Weather Vane's arrow: it turns to the heading the block reads, goes a little past it, and sways with the gusts.
 * Only for the eye: it runs on the client and nothing is saved.
 */
public class WeatherVaneBlockEntity extends BlockEntity {
    /** How hard the wind pulls the arrow round, and how much of its speed is left after a tick. */
    private static final float PULL = 0.05F;
    private static final float DRAG = 0.82F;
    /** Degrees the arrow sways to each side in the strongest wind. */
    private static final float SWAY = 9.0F;

    private float angle = Float.NaN;
    private float lastAngle;
    private float speed;

    public WeatherVaneBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WEATHER_VANE.get(), pos, state);
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, WeatherVaneBlockEntity vane) {
        float time = level.getGameTime() % 24000L + Math.floorMod(pos.asLong(), 100);
        float strength = state.getValue(WeatherVaneBlock.POWER) / 15.0F;
        float gust = strength * SWAY * (0.65F * Mth.sin(time * 0.09F) + 0.35F * Mth.sin(time * 0.23F));
        if (Float.isNaN(vane.angle)) {
            vane.angle = heading(state);
        }
        vane.lastAngle = vane.angle;
        vane.speed = (vane.speed + Mth.wrapDegrees(heading(state) + gust - vane.angle) * PULL) * DRAG;
        vane.angle += vane.speed;
    }

    /** Where the arrow points, in degrees clockwise from north. */
    public float getAngle(float partialTick) {
        return Float.isNaN(angle) ? heading(getBlockState()) : Mth.lerp(partialTick, lastAngle, angle);
    }

    private static float heading(BlockState state) {
        return state.getValue(WeatherVaneBlock.DIRECTION) * 22.5F;
    }
}
