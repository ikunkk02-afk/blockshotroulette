package com.shouyun.blockshotroulette.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import com.shouyun.blockshotroulette.BlockshotRoulette;

/**
 * Client-to-server tabletop interaction actions.
 */
public record TableActionPayload(BlockPos tablePos, int actionType, int param) implements CustomPacketPayload {
    public static final int ACTION_PICKUP_GUN = 0;
    public static final int ACTION_AIM_TARGET = 1;
    public static final int ACTION_AIM_SELF = 2;
    public static final int ACTION_FIRE_TARGET = 3;
    public static final int ACTION_FIRE_SELF = 4;
    public static final int ACTION_PUT_DOWN_GUN = 5;
    public static final int ACTION_USE_ITEM = 6;
    public static final int ACTION_REQUEST_SIT = 7;
    public static final int ACTION_START_AI = 8;

    public static final Type<TableActionPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(BlockshotRoulette.MODID, "table_action"));

    public static final StreamCodec<ByteBuf, TableActionPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, TableActionPayload::tablePos,
            ByteBufCodecs.VAR_INT, TableActionPayload::actionType,
            ByteBufCodecs.VAR_INT, TableActionPayload::param,
            TableActionPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
