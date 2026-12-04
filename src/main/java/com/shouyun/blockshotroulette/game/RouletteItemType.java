package com.shouyun.blockshotroulette.game;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import com.shouyun.blockshotroulette.BlockshotRoulette;

/**
 * All 8 tabletop items supported in 2-player Blockshot Roulette.
 */
public enum RouletteItemType {
    SPYGLASS("item_spyglass", 36, 16, true),
    MILK_BUCKET("item_milk_bucket", 38, 20, true),
    HANDSAW("item_handsaw", 42, 24, true),
    CHAINS("item_chains", 36, 18, true),
    GOLDEN_APPLE("item_golden_apple", 34, 16, true),
    INVERTER("item_inverter", 34, 16, true),
    ENDER_PEARL("item_ender_pearl", 38, 20, true),
    MINI_TOTEM("item_mini_totem", 36, 18, true);

    private final String assetId;
    private final int useDurationTicks;
    private final int effectTriggerTick;
    private final boolean hasBundledFallback;

    RouletteItemType(String assetId, int useDurationTicks, int effectTriggerTick, boolean hasBundledFallback) {
        this.assetId = assetId;
        this.useDurationTicks = useDurationTicks;
        this.effectTriggerTick = effectTriggerTick;
        this.hasBundledFallback = hasBundledFallback;
    }

    public String getAssetId() {
        return assetId;
    }

    public int getUseDurationTicks() {
        return useDurationTicks;
    }

    public int getEffectTriggerTick() {
        return effectTriggerTick;
    }

    public boolean hasBundledFallback() {
        return hasBundledFallback;
    }

    public ResourceLocation geoLocation() {
        return ResourceLocation.fromNamespaceAndPath(BlockshotRoulette.MODID, "geo/" + assetId + ".geo.json");
    }

    public ResourceLocation animationLocation() {
        return ResourceLocation.fromNamespaceAndPath(BlockshotRoulette.MODID, "animations/" + assetId + ".animation.json");
    }

    public ResourceLocation textureLocation() {
        return ResourceLocation.fromNamespaceAndPath(BlockshotRoulette.MODID, "textures/item/" + assetId + ".png");
    }

    public Component displayName() {
        return Component.translatable("item." + BlockshotRoulette.MODID + "." + assetId);
    }

    public Component description() {
        return Component.translatable("item." + BlockshotRoulette.MODID + "." + assetId + ".desc");
    }

    public static RouletteItemType byOrdinal(int ordinal) {
        RouletteItemType[] values = values();
        if (ordinal < 0 || ordinal >= values.length) {
            return SPYGLASS;
        }
        return values[ordinal];
    }

    public static RouletteItemType byAssetId(String id) {
        for (RouletteItemType type : values()) {
            if (type.assetId.equals(id)) {
                return type;
            }
        }
        return SPYGLASS;
    }
}
