package com.shouyun.blockshotroulette.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import com.shouyun.blockshotroulette.BlockshotRoulette;

/**
 * Client-to-server payload sent when the player presses F7 near a monster/Boss (or friend)
 * to jump straight into a 2-player Blockshot Roulette match without signing the waiver first.
 */
public record QuickChallengePayload(int targetedEntityId) implements CustomPacketPayload {
    public static final Type<QuickChallengePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(BlockshotRoulette.MODID, "quick_challenge"));

    public static final StreamCodec<ByteBuf, QuickChallengePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, QuickChallengePayload::targetedEntityId,
            QuickChallengePayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
