package com.shouyun.blockshotroulette.client.model;

import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

import com.shouyun.blockshotroulette.BlockshotRoulette;
import com.shouyun.blockshotroulette.block.RouletteTableBlockEntity;

public class RouletteTableModel extends GeoModel<RouletteTableBlockEntity> {
    private static final ResourceLocation MODEL =
            ResourceLocation.fromNamespaceAndPath(BlockshotRoulette.MODID, "geo/roulette_table.geo.json");
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(BlockshotRoulette.MODID, "textures/block/roulette_table.png");
    private static final ResourceLocation ANIMATION =
            ResourceLocation.fromNamespaceAndPath(BlockshotRoulette.MODID, "animations/roulette_table.animation.json");

    @Override
    public ResourceLocation getModelResource(RouletteTableBlockEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(RouletteTableBlockEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(RouletteTableBlockEntity animatable) {
        return ANIMATION;
    }
}
