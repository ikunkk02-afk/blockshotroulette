package com.shouyun.blockshotroulette.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import com.shouyun.blockshotroulette.BlockshotRoulette;

/**
 * Server-to-client packet opening the transparent waiver signing screen while focused on the 3D paper.
 */
public record OpenWaiverScreenPayload(BlockPos tablePos, int waiverEntityId, String defaultName)
        implements CustomPacketPayload {
    public static final Type<OpenWaiverScreenPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(BlockshotRoulette.MODID, "open_waiver_screen"));

    public static final StreamCodec<ByteBuf, OpenWaiverScreenPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, OpenWaiverScreenPayload::tablePos,
            ByteBufCodecs.VAR_INT, OpenWaiverScreenPayload::waiverEntityId,
            ByteBufCodecs.stringUtf8(32), OpenWaiverScreenPayload::defaultName,
            OpenWaiverScreenPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
