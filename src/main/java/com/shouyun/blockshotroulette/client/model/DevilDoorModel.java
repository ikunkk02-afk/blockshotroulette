package com.shouyun.blockshotroulette.client.model;

import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

import com.shouyun.blockshotroulette.BlockshotRoulette;
import com.shouyun.blockshotroulette.block.DevilDoorBlockEntity;

public class DevilDoorModel extends GeoModel<DevilDoorBlockEntity> {
    private static final ResourceLocation MODEL =
            ResourceLocation.fromNamespaceAndPath(BlockshotRoulette.MODID, "geo/devil_door.geo.json");
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(BlockshotRoulette.MODID, "textures/block/devil_door.png");
    private static final ResourceLocation ANIMATION =
            ResourceLocation.fromNamespaceAndPath(BlockshotRoulette.MODID, "animations/devil_door.animation.json");

    @Override
    public ResourceLocation getModelResource(DevilDoorBlockEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(DevilDoorBlockEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(DevilDoorBlockEntity animatable) {
        return ANIMATION;
    }
}
