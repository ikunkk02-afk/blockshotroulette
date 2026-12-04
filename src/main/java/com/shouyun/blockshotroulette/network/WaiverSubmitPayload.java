package com.shouyun.blockshotroulette.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import com.shouyun.blockshotroulette.BlockshotRoulette;

/**
 * Client-to-server submission of the player's typed name and handwritten 34x11 signature bitmap.
 */
public record WaiverSubmitPayload(BlockPos tablePos, String signerName, String signatureHex) implements CustomPacketPayload {
    public static final Type<WaiverSubmitPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(BlockshotRoulette.MODID, "waiver_submit"));

    public static final StreamCodec<ByteBuf, WaiverSubmitPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, WaiverSubmitPayload::tablePos,
            ByteBufCodecs.stringUtf8(32), WaiverSubmitPayload::signerName,
            ByteBufCodecs.stringUtf8(256), WaiverSubmitPayload::signatureHex,
            WaiverSubmitPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
