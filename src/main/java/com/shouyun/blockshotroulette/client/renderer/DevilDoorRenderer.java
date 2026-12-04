package com.shouyun.blockshotroulette.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

import com.shouyun.blockshotroulette.block.DevilDoorBlockEntity;
import com.shouyun.blockshotroulette.client.model.DevilDoorModel;

public class DevilDoorRenderer extends GeoBlockRenderer<DevilDoorBlockEntity> {
    public DevilDoorRenderer(BlockEntityRendererProvider.Context context) {
        super(new DevilDoorModel());
    }

    @Override
    public void render(DevilDoorBlockEntity animatable, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        int effectiveLight = packedLight;
        Level level = animatable.getLevel();
        if (level != null) {
            BlockPos pos = animatable.getBlockPos();
            int lSouth = LevelRenderer.getLightColor(level, pos.south());
            int lNorth = LevelRenderer.getLightColor(level, pos.north());
            int lAbove = LevelRenderer.getLightColor(level, pos.above());
            int blockL = Math.max(10, Math.max(LightTexture.block(packedLight),
                    Math.max(LightTexture.block(lAbove), Math.max(LightTexture.block(lSouth), LightTexture.block(lNorth)))));
            int skyL = Math.max(LightTexture.sky(packedLight),
                    Math.max(LightTexture.sky(lAbove), Math.max(LightTexture.sky(lSouth), LightTexture.sky(lNorth))));
            effectiveLight = LightTexture.pack(blockL, skyL);
        }
        super.render(animatable, partialTick, poseStack, bufferSource, effectiveLight, packedOverlay);
    }

    @Override
    public boolean shouldRenderOffScreen(DevilDoorBlockEntity blockEntity) {
        return true;
    }

    @Override
    public AABB getRenderBoundingBox(DevilDoorBlockEntity blockEntity) {
        return new AABB(blockEntity.getBlockPos()).inflate(2.5, 3.5, 2.5);
    }
}
