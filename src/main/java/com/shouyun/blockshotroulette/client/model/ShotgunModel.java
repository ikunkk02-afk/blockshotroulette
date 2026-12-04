package com.shouyun.blockshotroulette.client.model;

import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

import com.shouyun.blockshotroulette.BlockshotRoulette;
import com.shouyun.blockshotroulette.entity.ShotgunEntity;

public class ShotgunModel extends GeoModel<ShotgunEntity> {
    private static final ResourceLocation MODEL =
            ResourceLocation.fromNamespaceAndPath(BlockshotRoulette.MODID, "geo/shotgun.geo.json");
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(BlockshotRoulette.MODID, "textures/item/shotgun.png");
    private static final ResourceLocation ANIMATION =
            ResourceLocation.fromNamespaceAndPath(BlockshotRoulette.MODID, "animations/shotgun.animation.json");

    @Override
    public ResourceLocation getModelResource(ShotgunEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(ShotgunEntity animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(ShotgunEntity animatable) {
        return ANIMATION;
    }
}
