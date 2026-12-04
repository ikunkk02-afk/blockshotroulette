package com.shouyun.blockshotroulette.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import com.shouyun.blockshotroulette.BlockshotRoulette;

/**
 * Server-to-client HUD and table status snapshot (never leaks hidden chamber order).
 */
public record TableHudSyncPayload(
        BlockPos tablePos,
        int phaseOrdinal,
        int activeTurnSeat,
        int localSeat,
        String seat0Name,
        String seat1Name,
        int seat0Hp,
        int seat1Hp,
        int maxHp,
        int liveCount,
        int blankCount,
        int remainingShells,
        boolean sawedOff,
        int handcuffedSeat,
        boolean seat0Totem,
        boolean seat1Totem,
        int peekedShell,
        boolean deathDuel,
        int messageSeq,
        String statusMessage
) implements CustomPacketPayload {
    public static final Type<TableHudSyncPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(BlockshotRoulette.MODID, "table_hud_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, TableHudSyncPayload> STREAM_CODEC =
            StreamCodec.of(TableHudSyncPayload::encode, TableHudSyncPayload::decode);

    private static void encode(RegistryFriendlyByteBuf buf, TableHudSyncPayload msg) {
        buf.writeBlockPos(msg.tablePos);
        buf.writeVarInt(msg.phaseOrdinal);
        buf.writeVarInt(msg.activeTurnSeat);
        buf.writeVarInt(msg.localSeat);
        buf.writeUtf(msg.seat0Name, 32);
        buf.writeUtf(msg.seat1Name, 32);
        buf.writeVarInt(msg.seat0Hp);
        buf.writeVarInt(msg.seat1Hp);
        buf.writeVarInt(msg.maxHp);
        buf.writeVarInt(msg.liveCount);
        buf.writeVarInt(msg.blankCount);
        buf.writeVarInt(msg.remainingShells);
        buf.writeBoolean(msg.sawedOff);
        buf.writeVarInt(msg.handcuffedSeat);
        buf.writeBoolean(msg.seat0Totem);
        buf.writeBoolean(msg.seat1Totem);
        buf.writeVarInt(msg.peekedShell);
        buf.writeBoolean(msg.deathDuel);
        buf.writeVarInt(msg.messageSeq);
        buf.writeUtf(msg.statusMessage, 160);
    }

    private static TableHudSyncPayload decode(RegistryFriendlyByteBuf buf) {
        return new TableHudSyncPayload(
                buf.readBlockPos(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readUtf(32),
                buf.readUtf(32),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readVarInt(),
                buf.readUtf(160)
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
