package com.shouyun.blockshotroulette.item;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import com.shouyun.blockshotroulette.game.RouletteRoomBuilder;

/**
 * One-click vanilla-block roulette room builder wand.
 * Generates the complete industrial 15x9x19 room, places the linked Devil Door and 2-Player Table,
 * and positions the player cleanly at the Kick-Door entrance spot!
 */
public class RoomBuilderItem extends Item {
    public RoomBuilderItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand usedHand) {
        ItemStack stack = player.getItemInHand(usedHand);
        if (!level.isClientSide && level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            BlockPos origin = player.blockPosition().offset(
                    -RouletteRoomBuilder.OFFSET_SPAWN.getX(),
                    -RouletteRoomBuilder.OFFSET_SPAWN.getY(),
                    -RouletteRoomBuilder.OFFSET_SPAWN.getZ());
            BlockPos tablePos = RouletteRoomBuilder.buildRoom(serverLevel, origin);
            BlockPos spawn = origin.offset(RouletteRoomBuilder.OFFSET_SPAWN);
            serverPlayer.teleportTo(serverLevel, spawn.getX() + 0.5, spawn.getY() + 0.1, spawn.getZ() + 0.5, 180.0f, 3.0f);
            serverPlayer.displayClientMessage(
                    Component.literal("§a恶魔轮盘地下夜店密室已生成！（赌桌位于 " + tablePos.toShortString() + "）走出洗手间沿夜店走廊向前踹门入场！"),
                    false);
            player.getCooldowns().addCooldown(this, 40);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§7右键一键生成原版方块恶魔赌局房间"));
        tooltip.add(Component.literal("§7自动放置并关联恶魔之门、两人赌桌与顶灯"));
    }
}
