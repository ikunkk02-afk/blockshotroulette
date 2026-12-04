package com.shouyun.blockshotroulette.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import com.shouyun.blockshotroulette.BlockshotRoulette;

/**
 * Client-to-server confirmation of the pre-breach Stimulant vs Normal choice.
 */
public record PreMatchChoicePayload(BlockPos tablePos, BlockPos doorPos, boolean useStimulant)
        implements CustomPacketPayload {
    public static final Type<PreMatchChoicePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(BlockshotRoulette.MODID, "pre_match_choice"));

    public static final StreamCodec<RegistryFriendlyByteBuf, PreMatchChoicePayload> STREAM_CODEC =
            StreamCodec.of(PreMatchChoicePayload::encode, PreMatchChoicePayload::decode);

    private static void encode(RegistryFriendlyByteBuf buf, PreMatchChoicePayload msg) {
        buf.writeBlockPos(msg.tablePos);
        buf.writeBlockPos(msg.doorPos);
        buf.writeBoolean(msg.useStimulant);
    }

    private static PreMatchChoicePayload decode(RegistryFriendlyByteBuf buf) {
        return new PreMatchChoicePayload(
                buf.readBlockPos(),
                buf.readBlockPos(),
                buf.readBoolean()
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
