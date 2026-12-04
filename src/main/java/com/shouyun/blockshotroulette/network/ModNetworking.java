package com.shouyun.blockshotroulette.network;

import java.util.Comparator;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import com.shouyun.blockshotroulette.BlockshotRoulette;
import com.shouyun.blockshotroulette.block.RouletteTableBlockEntity;
import com.shouyun.blockshotroulette.client.ClientPacketHandler;
import com.shouyun.blockshotroulette.game.BossProfile;
import com.shouyun.blockshotroulette.game.GamePhase;
import com.shouyun.blockshotroulette.game.RouletteRoomBuilder;
import com.shouyun.blockshotroulette.registry.ModDimensions;

/**
 * Registers all C2S and S2C NeoForge payloads cleanly without leaking client classes on dedicated servers.
 */
public final class ModNetworking {
    private ModNetworking() {}

    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(BlockshotRoulette.MODID).versioned("1");

        registrar.playToServer(TableActionPayload.TYPE, TableActionPayload.STREAM_CODEC, ModNetworking::handleTableAction);
        registrar.playToServer(WaiverSubmitPayload.TYPE, WaiverSubmitPayload.STREAM_CODEC, ModNetworking::handleWaiverSubmit);
        registrar.playToServer(QuickChallengePayload.TYPE, QuickChallengePayload.STREAM_CODEC, ModNetworking::handleQuickChallenge);
        registrar.playToServer(PreMatchChoicePayload.TYPE, PreMatchChoicePayload.STREAM_CODEC, ModNetworking::handlePreMatchChoice);

        registrar.playToClient(IntroCutscenePayload.TYPE, IntroCutscenePayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientPacketHandler.handleIntroCutscene(payload)));
        registrar.playToClient(OpenWaiverScreenPayload.TYPE, OpenWaiverScreenPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientPacketHandler.handleOpenWaiver(payload)));
        registrar.playToClient(OpenPreMatchChoicePayload.TYPE, OpenPreMatchChoicePayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientPacketHandler.handleOpenPreMatchChoice(payload)));
        registrar.playToClient(TableHudSyncPayload.TYPE, TableHudSyncPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientPacketHandler.handleHudSync(payload)));
        registrar.playToClient(ScreenEffectPayload.TYPE, ScreenEffectPayload.STREAM_CODEC,
                (payload, ctx) -> ctx.enqueueWork(() -> ClientPacketHandler.handleScreenEffect(payload)));
    }

    private static void handleTableAction(TableActionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                if (player.level().getBlockEntity(payload.tablePos()) instanceof RouletteTableBlockEntity table) {
                    table.handleTableAction(player, payload);
                }
            }
        });
    }

    private static void handleWaiverSubmit(WaiverSubmitPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                if (player.level().getBlockEntity(payload.tablePos()) instanceof RouletteTableBlockEntity table) {
                    table.handleWaiverSubmit(player, payload.signerName(), payload.signatureHex());
                }
            }
        });
    }

    private static void handlePreMatchChoice(PreMatchChoicePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                if (player.level().getBlockEntity(payload.tablePos()) instanceof RouletteTableBlockEntity table) {
                    table.handlePreMatchChoice(player, payload.doorPos(), payload.useStimulant());
                }
            }
        });
    }

    private static void handleQuickChallenge(QuickChallengePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            ServerLevel level = player.serverLevel();
            LivingEntity opponent = resolveNearbyOpponent(level, player, payload.targetedEntityId());
            if (opponent == null) {
                player.displayClientMessage(Component.literal("§e附近 16 格内没有找到 Boss、敌对怪物或好友，靠近后再按 F7！"), true);
                return;
            }

            // Reuse an idle table right next to the player (<=16 blocks), otherwise host the match
            // inside the dedicated void Roulette Room dimension so the Overworld stays 100% clean!
            RouletteTableBlockEntity table = findNearestIdleTable(level, player.blockPosition(), 16);
            if (table == null) {
                table = ModDimensions.getOrCreateIdleArena(player.getServer());
            }
            if (table == null) {
                // Emergency fallback only if custom dimension isn't loaded
                int targetY = Math.min(level.getMaxBuildHeight() - 12,
                        Math.max(player.getBlockY() + 24, level.getMinBuildHeight() + 8));
                BlockPos origin = new BlockPos(player.getBlockX() - 7, targetY, player.getBlockZ() - 7);
                BlockPos tablePos = RouletteRoomBuilder.buildRoom(level, origin);
                if (level.getBlockEntity(tablePos) instanceof RouletteTableBlockEntity built) {
                    table = built;
                }
            }
            if (table == null) {
                return;
            }

            // Always record original pre-match position & dimension for death recovery and post-match return
            table.saveReturnLocation(player);
            BlockshotRoulette.savePlayerReturnLocation(player);

            if (opponent instanceof ServerPlayer friendPlayer) {
                table.saveReturnLocation(friendPlayer);
                BlockshotRoulette.savePlayerReturnLocation(friendPlayer);
                table.startFullF7PvpSequence(player, friendPlayer);
            } else {
                BossProfile profile = BossProfile.fromEntity(opponent);
                table.startOrPromptF7MobSequence(player, profile, opponent);
            }
        });
    }

    private static LivingEntity resolveNearbyOpponent(ServerLevel level, ServerPlayer player, int targetedId) {
        if (targetedId >= 0) {
            Entity target = level.getEntity(targetedId);
            if (target instanceof PartEntity<?> part
                    && part.getParent() instanceof LivingEntity parent
                    && parent.isAlive()
                    && BossProfile.isEligibleBossOrHostile(parent)) {
                return parent;
            }
            if (target instanceof ServerPlayer friend && friend != player && friend.isAlive() && !friend.isSpectator()
                    && friend.distanceToSqr(player) <= 20.0 * 20.0) {
                return friend;
            }
            if (target instanceof LivingEntity living && living != player && living.isAlive()
                    && living.distanceToSqr(player) <= 20.0 * 20.0
                    && BossProfile.isEligibleBossOrHostile(living)) {
                return living;
            }
        }

        AABB search = player.getBoundingBox().inflate(16.0);
        // Priority 1: Major Bosses (Ender Dragon, Wither, Warden)
        List<LivingEntity> bosses = level.getEntitiesOfClass(LivingEntity.class, search,
                e -> e != player && e.isAlive() && BossProfile.isMajorBoss(e));
        if (!bosses.isEmpty()) {
            bosses.sort(Comparator.comparingDouble(e -> e.distanceToSqr(player)));
            return bosses.get(0);
        }

        // Priority 2: Other Hostile Monsters (strictly excludes passive/friendly mobs!)
        List<Mob> hostiles = level.getEntitiesOfClass(Mob.class, search,
                m -> m.isAlive() && BossProfile.isEligibleBossOrHostile(m));
        if (!hostiles.isEmpty()) {
            hostiles.sort(Comparator.comparingDouble(m -> m.distanceToSqr(player)));
            return hostiles.get(0);
        }

        // Priority 3: Nearby Friend for 2P PvP
        List<ServerPlayer> friends = level.getEntitiesOfClass(ServerPlayer.class, search,
                p -> p != player && p.isAlive() && !p.isSpectator());
        if (!friends.isEmpty()) {
            friends.sort(Comparator.comparingDouble(p -> p.distanceToSqr(player)));
            return friends.get(0);
        }
        return null;
    }

    private static RouletteTableBlockEntity findNearestIdleTable(ServerLevel level, BlockPos center, int radius) {
        RouletteTableBlockEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -6, -radius), center.offset(radius, 6, radius))) {
            if (level.getBlockEntity(pos) instanceof RouletteTableBlockEntity table
                    && (table.getPhase() == GamePhase.WAITING || table.getPhase() == GamePhase.MATCH_OVER)) {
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
