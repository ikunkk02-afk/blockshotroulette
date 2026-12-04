package com.shouyun.blockshotroulette.registry;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import com.shouyun.blockshotroulette.BlockshotRoulette;
import com.shouyun.blockshotroulette.block.RouletteTableBlockEntity;
import com.shouyun.blockshotroulette.game.GamePhase;
import com.shouyun.blockshotroulette.game.RouletteRoomBuilder;

/**
 * Dedicated void dimension (blockshotroulette:roulette_room) that hosts all F7 Roulette Room arenas,
 * keeping the Overworld / Nether / End completely clean without leaving floating rooms behind.
 */
public final class ModDimensions {
    public static final ResourceKey<Level> ROULETTE_ROOM = ResourceKey.create(
            Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(BlockshotRoulette.MODID, "roulette_room"));

    public static final int ARENA_Y = 64;
    public static final int ARENA_STRIDE_X = 64;

    private ModDimensions() {}

    @Nullable
    public static ServerLevel getRouletteRoomLevel(@Nullable MinecraftServer server) {
        return server != null ? server.getLevel(ROULETTE_ROOM) : null;
    }

    public static boolean isRouletteDimension(Level level) {
        return level.dimension().equals(ROULETTE_ROOM);
    }

    /**
     * Finds an idle roulette room arena in the dedicated dimension, or builds a fresh one if all existing slots are busy.
     */
    @Nullable
    public static RouletteTableBlockEntity getOrCreateIdleArena(@Nullable MinecraftServer server) {
        ServerLevel roomLevel = getRouletteRoomLevel(server);
        if (roomLevel == null) {
            return null;
        }
        // Scan up to 16 parallel arena slots spaced 64 blocks apart along +X
        for (int slot = 0; slot < 16; slot++) {
            BlockPos origin = new BlockPos(slot * ARENA_STRIDE_X, ARENA_Y, 0);
            BlockPos tablePos = origin.offset(RouletteRoomBuilder.OFFSET_TABLE);
            roomLevel.getChunkAt(tablePos);
            if (roomLevel.getBlockEntity(tablePos) instanceof RouletteTableBlockEntity existing) {
                if (existing.getPhase() == GamePhase.WAITING || existing.getPhase() == GamePhase.MATCH_OVER) {
                    return existing;
                }
                continue;
            }
            // Build this slot's underground Buckshot Roulette venue cleanly inside the void dimension
            BlockPos builtTablePos = RouletteRoomBuilder.buildRoom(roomLevel, origin);
            if (roomLevel.getBlockEntity(builtTablePos) instanceof RouletteTableBlockEntity built) {
                return built;
            }
        }
        return null;
    }
}
