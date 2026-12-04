package com.shouyun.blockshotroulette.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import com.shouyun.blockshotroulette.BlockshotRoulette;
import com.shouyun.blockshotroulette.block.DevilDoorBlockEntity;
import com.shouyun.blockshotroulette.block.RouletteTableBlockEntity;
import com.shouyun.blockshotroulette.game.BossProfile;
import com.shouyun.blockshotroulette.game.RouletteRoomBuilder;
import com.shouyun.blockshotroulette.item.StimulantItem;
import com.shouyun.blockshotroulette.registry.ModDimensions;
import com.shouyun.blockshotroulette.registry.ModItems;
import net.minecraft.world.item.ItemStack;

/**
 * Utility commands for instant testing and server hosting:
 * - /roulette buildroom
 * - /roulette start [dealer|pvp|ender_dragon|wither|warden]
 * - /roulette kickdoor
 * - /roulette reset
 */
public final class RouletteCommands {
    private RouletteCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("roulette")
                .then(Commands.literal("buildroom")
                        .executes(RouletteCommands::buildRoom))
                .then(Commands.literal("room")
                        .executes(RouletteCommands::enterDedicatedRoom))
                .then(Commands.literal("start")
                        .executes(ctx -> startMatch(ctx, "dealer"))
                        .then(Commands.argument("mode", StringArgumentType.word())
                                .suggests((ctx, builder) -> {
                                    builder.suggest("dealer");
                                    builder.suggest("pvp");
                                    builder.suggest("ender_dragon");
                                    builder.suggest("wither");
                                    builder.suggest("warden");
                                    return builder.buildFuture();
                                })
                                .executes(ctx -> startMatch(ctx, StringArgumentType.getString(ctx, "mode")))))
                .then(Commands.literal("kickdoor")
                        .executes(RouletteCommands::kickDoor))
                .then(Commands.literal("waiver")
                        .executes(RouletteCommands::openWaiver))
                .then(Commands.literal("return")
                        .executes(RouletteCommands::returnToOrigin))
                .then(Commands.literal("stimulant")
                        .executes(RouletteCommands::giveOrArmStimulant))
                .then(Commands.literal("reset")
                        .executes(RouletteCommands::resetNearest)));
    }

    private static int buildRoom(CommandContext<CommandSourceStack> ctx) {
        if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) {
            return 0;
        }
        ServerLevel level = player.serverLevel();
        BlockPos origin = player.blockPosition().offset(
                -RouletteRoomBuilder.OFFSET_SPAWN.getX(),
                -RouletteRoomBuilder.OFFSET_SPAWN.getY(),
                -RouletteRoomBuilder.OFFSET_SPAWN.getZ());
        BlockPos tablePos = RouletteRoomBuilder.buildRoom(level, origin);
        BlockPos spawn = origin.offset(RouletteRoomBuilder.OFFSET_SPAWN);
        player.teleportTo(level, spawn.getX() + 0.5, spawn.getY() + 0.1, spawn.getZ() + 0.5, 180.0f, 3.0f);
        if (!player.getInventory().contains(new ItemStack(ModItems.STIMULANT.get()))) {
            player.addItem(new ItemStack(ModItems.STIMULANT.get(), 1));
        }
        ctx.getSource().sendSuccess(() -> Component.literal("§a已生成恶魔轮盘密室（并附赠 1 支恶魔兴奋剂），赌桌位于 " + tablePos.toShortString()), false);
        return 1;
    }

    private static int giveOrArmStimulant(CommandContext<CommandSourceStack> ctx) {
        if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) {
            return 0;
        }
        StimulantItem.armDeathDuel(player);
        return 1;
    }

    private static int startMatch(CommandContext<CommandSourceStack> ctx, String mode) {
        if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) {
            return 0;
        }
        RouletteTableBlockEntity table = findNearestTable(player.serverLevel(), player.blockPosition(), 20);
        if (table == null) {
            ctx.getSource().sendFailure(Component.literal("§c附近 20 格内未找到恶魔赌桌，请先运行 /roulette buildroom"));
            return 0;
        }
        boolean pvp = "pvp".equalsIgnoreCase(mode);
        BossProfile profile = pvp ? BossProfile.DEALER : BossProfile.byId(mode);
        table.startCommandMatch(player, pvp, profile, true);
        return 1;
    }

    private static int openWaiver(CommandContext<CommandSourceStack> ctx) {
        if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) {
            return 0;
        }
        RouletteTableBlockEntity table = findNearestTable(player.serverLevel(), player.blockPosition(), 20);
        if (table == null) {
            ctx.getSource().sendFailure(Component.literal("§c附近未找到恶魔赌桌！"));
            return 0;
        }
        table.triggerWaiverCeremony(player);
        return 1;
    }

    private static int enterDedicatedRoom(CommandContext<CommandSourceStack> ctx) {
        if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) {
            return 0;
        }
        RouletteTableBlockEntity table = ModDimensions.getOrCreateIdleArena(player.getServer());
        if (table == null || !(table.getLevel() instanceof ServerLevel roomLevel)) {
            ctx.getSource().sendFailure(Component.literal("§c恶魔轮盘专属维度尚未就绪！"));
            return 0;
        }
        table.saveReturnLocation(player);
        BlockshotRoulette.savePlayerReturnLocation(player);
        BlockPos origin = table.getBlockPos().subtract(RouletteRoomBuilder.OFFSET_TABLE);
        BlockPos spawn = origin.offset(RouletteRoomBuilder.OFFSET_SPAWN);
        player.stopRiding();
        player.teleportTo(roomLevel, spawn.getX() + 0.5, spawn.getY() + 0.1, spawn.getZ() + 0.5, 180.0f, 3.0f);
        ctx.getSource().sendSuccess(() -> Component.literal("§a已进入恶魔轮盘专属维度密室！输入 /roulette return 可随时返回原世界。"), false);
        return 1;
    }

    private static int returnToOrigin(CommandContext<CommandSourceStack> ctx) {
        if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) {
            return 0;
        }
        RouletteTableBlockEntity table = findNearestTable(player.serverLevel(), player.blockPosition(), 36);
        if (table != null && table.teleportPlayerBack(player)) {
            ctx.getSource().sendSuccess(() -> Component.literal("§a已返回原位置！"), false);
            return 1;
        }
        if (BlockshotRoulette.teleportPlayerToGlobalReturn(player)) {
            ctx.getSource().sendSuccess(() -> Component.literal("§a已返回原位置！"), false);
            return 1;
        }
        ctx.getSource().sendFailure(Component.literal("§e没有可返回的原位置记录。"));
        return 0;
    }

    private static int kickDoor(CommandContext<CommandSourceStack> ctx) {
        if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) {
            return 0;
        }
        ServerLevel level = player.serverLevel();
        BlockPos center = player.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-16, -4, -16), center.offset(16, 4, 16))) {
            if (level.getBlockEntity(pos) instanceof DevilDoorBlockEntity door) {
                door.onPlayerInteract(player);
                return 1;
            }
        }
        ctx.getSource().sendFailure(Component.literal("§c附近未找到恶魔之门！"));
        return 0;
    }

    private static int resetNearest(CommandContext<CommandSourceStack> ctx) {
        if (!(ctx.getSource().getEntity() instanceof ServerPlayer player)) {
            return 0;
        }
        RouletteTableBlockEntity table = findNearestTable(player.serverLevel(), player.blockPosition(), 20);
        if (table == null) {
            ctx.getSource().sendFailure(Component.literal("§c附近未找到恶魔赌桌！"));
            return 0;
        }
        table.resetMatch(player.serverLevel());
        ctx.getSource().sendSuccess(() -> Component.literal("§e已重置赌桌对局状态。"), false);
        return 1;
    }

    private static RouletteTableBlockEntity findNearestTable(ServerLevel level, BlockPos center, int radius) {
        RouletteTableBlockEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -4, -radius), center.offset(radius, 4, radius))) {
            if (level.getBlockEntity(pos) instanceof RouletteTableBlockEntity table) {
                double d = pos.distSqr(center);
                if (d < bestDist) {
                    bestDist = d;
                    best = table;
                }
            }
        }
        return best;
    }
}
