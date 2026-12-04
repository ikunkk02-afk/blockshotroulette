package com.shouyun.blockshotroulette.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import com.shouyun.blockshotroulette.BlockshotRoulette;

/**
 * Server-to-client cinematic screen feedback (recoil shake, blackout flash, spyglass reveal, totem save).
 */
public record ScreenEffectPayload(int effectType, float intensity) implements CustomPacketPayload {
    public static final int EFFECT_RECOIL = 0;
    public static final int EFFECT_BLACKOUT = 1;
    public static final int EFFECT_BLANK_CLICK = 2;
    public static final int EFFECT_SPYGLASS_LIVE = 3;
    public static final int EFFECT_SPYGLASS_BLANK = 4;
    public static final int EFFECT_TOTEM_SAVE = 5;
    public static final int EFFECT_BOSS_ROAR = 6;
    public static final int EFFECT_STIMULANT = 7;
    public static final int EFFECT_ITEM_IMPACT = 8;
    public static final int EFFECT_MATCH_VICTORY = 9;
    public static final int EFFECT_MATCH_DEFEAT = 10;

    public static final Type<ScreenEffectPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(BlockshotRoulette.MODID, "screen_effect"));

    public static final StreamCodec<ByteBuf, ScreenEffectPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ScreenEffectPayload::effectType,
            ByteBufCodecs.FLOAT, ScreenEffectPayload::intensity,
            ScreenEffectPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
