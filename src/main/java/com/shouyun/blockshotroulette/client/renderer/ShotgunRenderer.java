package com.shouyun.blockshotroulette.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

import com.shouyun.blockshotroulette.client.model.ShotgunModel;
import com.shouyun.blockshotroulette.entity.ShotgunEntity;

/**
 * Renders the 3D animated shotgun and dynamically hides the barrel_tip bone while sawed off.
 */
public class ShotgunRenderer extends GeoEntityRenderer<ShotgunEntity> {
    public ShotgunRenderer(EntityRendererProvider.Context context) {
        super(context, new ShotgunModel());
    }

    @Override
    protected void applyRotations(ShotgunEntity animatable, PoseStack poseStack, float ageInTicks,
                                  float rotationYaw, float partialTick, float nativeScale) {
        float entityYaw = Mth.rotLerp(partialTick, animatable.yRotO, animatable.getYRot());
        super.applyRotations(animatable, poseStack, ageInTicks, entityYaw, partialTick, nativeScale);
    }

    @Override
    public void preRender(PoseStack poseStack, ShotgunEntity animatable, BakedGeoModel model,
                          MultiBufferSource bufferSource, VertexConsumer buffer,
                          boolean isReRender, float partialTick, int packedLight, int packedOverlay, int colour) {
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
        model.getBone("barrel_tip").ifPresent(bone -> bone.setHidden(animatable.isSawedOff()));
    }
}
