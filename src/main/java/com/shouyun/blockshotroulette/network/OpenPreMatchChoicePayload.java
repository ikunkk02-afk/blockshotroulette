package com.shouyun.blockshotroulette.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import com.shouyun.blockshotroulette.BlockshotRoulette;

/**
 * Server-to-client prompt opened outside the Devil Door so the player chooses
 * whether to inject the Stimulant (Death Duel) before kicking open the door.
 */
public record OpenPreMatchChoicePayload(BlockPos tablePos, BlockPos doorPos, String bossName, int bossMaxHp)
        implements CustomPacketPayload {
    public static final Type<OpenPreMatchChoicePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(BlockshotRoulette.MODID, "open_pre_match_choice"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenPreMatchChoicePayload> STREAM_CODEC =
            StreamCodec.of(OpenPreMatchChoicePayload::encode, OpenPreMatchChoicePayload::decode);

    private static void encode(RegistryFriendlyByteBuf buf, OpenPreMatchChoicePayload msg) {
        buf.writeBlockPos(msg.tablePos);
        buf.writeBlockPos(msg.doorPos);
        buf.writeUtf(msg.bossName, 48);
        buf.writeVarInt(msg.bossMaxHp);
    }

    private static OpenPreMatchChoicePayload decode(RegistryFriendlyByteBuf buf) {
        return new OpenPreMatchChoicePayload(
                buf.readBlockPos(),
                buf.readBlockPos(),
                buf.readUtf(48),
                buf.readVarInt()
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
