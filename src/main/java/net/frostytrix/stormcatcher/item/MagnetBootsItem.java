package net.frostytrix.stormcatcher.item;

import java.util.List;
import net.frostytrix.stormcatcher.registry.ModArmorMaterials;
import net.frostytrix.stormcatcher.registry.ModTags;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Iron boots soled with magnetite. Against a wall of {@code #stormcatcher:magnetic} blocks (iron blocks, bars, doors,
 * anvils...) you walk straight up it at {@link #CLIMB_SPEED} while pushing into it, cling in place while sneaking and
 * otherwise slide down slowly; touching such a wall cancels your fall. Movement is simulated by the wearer's client,
 * so the climb runs there; both sides clear the fall.
 */
public class MagnetBootsItem extends ArmorItem {
    public static final double CLIMB_SPEED = 0.2;
    public static final double SLIDE_SPEED = -0.15;
    private static final double REACH = 0.08;

    public MagnetBootsItem(Properties properties) {
        super(ModArmorMaterials.MAGNET, ArmorItem.Type.BOOTS, properties);
    }

    public static boolean wearing(LivingEntity entity) {
        return entity.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof MagnetBootsItem;
    }

    /** Whether a magnetic block's side is within a hair of {@code entity}'s body. */
    public static boolean touchingMagneticWall(LivingEntity entity) {
        AABB body = entity.getBoundingBox();
        AABB reach = new AABB(body.minX - REACH, body.minY + 0.1, body.minZ - REACH, body.maxX + REACH, body.maxY - 0.1, body.maxZ + REACH);
        Level level = entity.level();
        for (BlockPos pos : BlockPos.betweenClosed(Mth.floor(reach.minX), Mth.floor(reach.minY), Mth.floor(reach.minZ),
                Mth.floor(reach.maxX), Mth.floor(reach.maxY), Mth.floor(reach.maxZ))) {
            BlockState state = level.getBlockState(pos);
            if (!state.is(ModTags.MAGNETIC)) {
                continue;
            }
            VoxelShape shape = state.getCollisionShape(level, pos);
            if (!shape.isEmpty() && shape.toAabbs().stream().anyMatch(box -> box.move(pos).intersects(reach))) {
                return true;
            }
        }
        return false;
    }

    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        if (!wearing(player) || player.getAbilities().flying || player.isFallFlying() || !touchingMagneticWall(player)) {
            return;
        }
        player.resetFallDistance();
        if (player.level().isClientSide && player.isLocalPlayer()) {
            climb(player);
        }
    }

    /** One tick on the wall: up while pushing into it, held while sneaking, a slow slide otherwise. */
    public static void climb(Player player) {
        Vec3 motion = player.getDeltaMovement();
        double y;
        if (player.isShiftKeyDown()) {
            y = Math.max(motion.y, 0.0);
        } else if (player.horizontalCollision) {
            y = CLIMB_SPEED;
        } else {
            y = Math.max(motion.y, SLIDE_SPEED);
        }
        player.setDeltaMovement(motion.x, y, motion.z);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.stormcatcher.magnet_boots.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
