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

import com.shouyun.blockshotroulette.block.RouletteTableBlockEntity;
import com.shouyun.blockshotroulette.client.model.RouletteTableModel;

public class RouletteTableRenderer extends GeoBlockRenderer<RouletteTableBlockEntity> {
    public RouletteTableRenderer(BlockEntityRendererProvider.Context context) {
        super(new RouletteTableModel());
    }

    @Override
    public void render(RouletteTableBlockEntity animatable, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        int effectiveLight = packedLight;
        Level level = animatable.getLevel();
        if (level != null) {
            BlockPos above = animatable.getBlockPos().above();
            int aboveLight = LevelRenderer.getLightColor(level, above);
            int blockL = Math.max(12, Math.max(LightTexture.block(packedLight), LightTexture.block(aboveLight)));
            int skyL = Math.max(LightTexture.sky(packedLight), LightTexture.sky(aboveLight));
            effectiveLight = LightTexture.pack(blockL, skyL);
        }
        super.render(animatable, partialTick, poseStack, bufferSource, effectiveLight, packedOverlay);
    }

    @Override
    public boolean shouldRenderOffScreen(RouletteTableBlockEntity blockEntity) {
        return true;
    }

    @Override
    public AABB getRenderBoundingBox(RouletteTableBlockEntity blockEntity) {
        return new AABB(blockEntity.getBlockPos()).inflate(3.0, 2.5, 2.5);
    }
}
