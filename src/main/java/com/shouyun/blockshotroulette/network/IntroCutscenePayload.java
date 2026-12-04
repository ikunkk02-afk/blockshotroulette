package com.shouyun.blockshotroulette.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import com.shouyun.blockshotroulette.BlockshotRoulette;

/**
 * Server-to-client kick-door entrance camera rail trigger.
 */
public record IntroCutscenePayload(BlockPos doorPos, BlockPos tablePos, int seatIndex, int durationTicks)
        implements CustomPacketPayload {
    public static final Type<IntroCutscenePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(BlockshotRoulette.MODID, "intro_cutscene"));

    public static final StreamCodec<ByteBuf, IntroCutscenePayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, IntroCutscenePayload::doorPos,
            BlockPos.STREAM_CODEC, IntroCutscenePayload::tablePos,
            ByteBufCodecs.VAR_INT, IntroCutscenePayload::seatIndex,
            ByteBufCodecs.VAR_INT, IntroCutscenePayload::durationTicks,
            IntroCutscenePayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
