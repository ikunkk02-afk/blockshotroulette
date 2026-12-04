package com.shouyun.blockshotroulette.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

import com.shouyun.blockshotroulette.client.model.ShotgunShellModel;
import com.shouyun.blockshotroulette.entity.ShotgunShellEntity;

public class ShotgunShellRenderer extends GeoEntityRenderer<ShotgunShellEntity> {
    public ShotgunShellRenderer(EntityRendererProvider.Context context) {
        super(context, new ShotgunShellModel());
    }

    @Override
    protected void applyRotations(ShotgunShellEntity animatable, PoseStack poseStack, float ageInTicks,
                                  float rotationYaw, float partialTick, float nativeScale) {
        float entityYaw = Mth.rotLerp(partialTick, animatable.yRotO, animatable.getYRot());
        super.applyRotations(animatable, poseStack, ageInTicks, entityYaw, partialTick, nativeScale);
    }
}
