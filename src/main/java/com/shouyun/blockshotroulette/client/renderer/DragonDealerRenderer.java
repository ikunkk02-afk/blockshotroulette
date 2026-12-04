package com.shouyun.blockshotroulette.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.Level;

import com.shouyun.blockshotroulette.entity.DragonDealerEntity;

/**
 * Renders DragonDealerEntity using the genuine vanilla EnderDragonRenderer & EnderDragon model/textures
 * scaled down to 0.30x so the real Ender Dragon hovers menacingly across the roulette table!
 */
public class DragonDealerRenderer extends EntityRenderer<DragonDealerEntity> {
    private static final float DRAGON_SCALE = 0.30f;
    private static final ResourceLocation DRAGON_TEXTURE =
            ResourceLocation.withDefaultNamespace("textures/entity/enderdragon/dragon.png");

    private final EnderDragonRenderer vanillaDragonRenderer;
    private EnderDragon visualDragon = null;
    private Level cachedLevel = null;
    private int lastSyncedTick = -1;

    public DragonDealerRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.vanillaDragonRenderer = new EnderDragonRenderer(context);
    }

    private EnderDragon getOrCreateVisualDragon(Level level) {
        if (visualDragon == null || cachedLevel != level) {
            cachedLevel = level;
            visualDragon = EntityType.ENDER_DRAGON.create(level);
            lastSyncedTick = -1;
            if (visualDragon != null) {
                for (int i = 0; i < visualDragon.positions.length; i++) {
                    visualDragon.positions[i][0] = 180.0;
                    visualDragon.positions[i][1] = 0.0;
                    visualDragon.positions[i][2] = 0.0;
                }
                visualDragon.posPointer = 0;
                visualDragon.flapTime = 0.0f;
                visualDragon.oFlapTime = 0.0f;
            }
        }
        return visualDragon;
    }

    @Override
    public void render(DragonDealerEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        EnderDragon dragon = getOrCreateVisualDragon(entity.level());
        if (dragon == null) {
            return;
        }

        // Advance the vanilla dragon's wing-flap & undulating neck/tail ring buffer once per client tick
        if (entity.tickCount != lastSyncedTick) {
            lastSyncedTick = entity.tickCount;
            dragon.tickCount = entity.tickCount;
            dragon.oFlapTime = dragon.flapTime;
            dragon.flapTime += 0.045f;
            dragon.hurtTime = entity.getHurtFlash();
            dragon.dragonDeathTime = 0;

            if (dragon.posPointer < 0) {
                dragon.posPointer = 0;
            }
            dragon.posPointer = (dragon.posPointer + 1) % dragon.positions.length;
            double time = entity.tickCount * 0.12;
            // 180 deg in vanilla EnderDragonRenderer points the -Z head directly South (+Z) at Seat 0!
            double targetYaw = 180.0 + entity.getHeadYaw() + Math.sin(time * 0.65) * 4.5;
            double targetHeight = Math.sin(time) * 0.22 - (entity.getHeadPitch() * 0.015);
            dragon.positions[dragon.posPointer][0] = targetYaw;
            dragon.positions[dragon.posPointer][1] = targetHeight;
            dragon.positions[dragon.posPointer][2] = 0.0;
        }

        int brightLight = LightTexture.pack(
                Math.max(11, LightTexture.block(packedLight)),
                LightTexture.sky(packedLight));

        float hoverBob = Mth.sin((entity.tickCount + partialTick) * 0.11f) * 0.08f;

        poseStack.pushPose();
        poseStack.translate(0.0, hoverBob, 0.0);
        // Proud hovering posture: lift head & chest slightly so the dragon stares level across the table
        poseStack.mulPose(Axis.XP.rotationDegrees(-12.0f));
        poseStack.scale(DRAGON_SCALE, DRAGON_SCALE, DRAGON_SCALE);
        vanillaDragonRenderer.render(dragon, 0.0f, partialTick, poseStack, bufferSource, brightLight);
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(DragonDealerEntity entity) {
        return DRAGON_TEXTURE;
    }
}
