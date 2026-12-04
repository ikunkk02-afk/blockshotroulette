package com.shouyun.blockshotroulette.client.model;

import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

import com.shouyun.blockshotroulette.BlockshotRoulette;
import com.shouyun.blockshotroulette.entity.ShotgunShellEntity;

public class ShotgunShellModel extends GeoModel<ShotgunShellEntity> {
    private static final ResourceLocation MODEL =
            ResourceLocation.fromNamespaceAndPath(BlockshotRoulette.MODID, "geo/shotgun_shell.geo.json");
    private static final ResourceLocation ANIMATION =
            ResourceLocation.fromNamespaceAndPath(BlockshotRoulette.MODID, "animations/shotgun_shell.animation.json");
    private static final ResourceLocation TEX_LIVE =
            ResourceLocation.fromNamespaceAndPath(BlockshotRoulette.MODID, "textures/item/shell_live.png");
    private static final ResourceLocation TEX_BLANK =
            ResourceLocation.fromNamespaceAndPath(BlockshotRoulette.MODID, "textures/item/shell_blank.png");
    private static final ResourceLocation TEX_UNKNOWN =
            ResourceLocation.fromNamespaceAndPath(BlockshotRoulette.MODID, "textures/item/shell_unknown.png");

    @Override
    public ResourceLocation getModelResource(ShotgunShellEntity animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(ShotgunShellEntity animatable) {
        return switch (animatable.getShellKind()) {
            case ShotgunShellEntity.KIND_LIVE -> TEX_LIVE;
            case ShotgunShellEntity.KIND_BLANK -> TEX_BLANK;
            default -> TEX_UNKNOWN;
        };
    }

    @Override
    public ResourceLocation getAnimationResource(ShotgunShellEntity animatable) {
        return ANIMATION;
    }
}
