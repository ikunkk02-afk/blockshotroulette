package com.shouyun.blockshotroulette.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ComparatorMode;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

import com.shouyun.blockshotroulette.client.model.TablePropModel;
import com.shouyun.blockshotroulette.entity.TablePropEntity;
import com.shouyun.blockshotroulette.game.RouletteItemType;

/**
 * Renders tabletop props using authentic vanilla Minecraft items/blocks wherever a vanilla counterpart exists
 * (Spyglass, Milk Bucket, Chain, Golden Apple, Ender Pearl, Totem of Undying, 3D Redstone Comparator),
 * while keeping the bespoke 3D GeckoLib model for the Netherite Handsaw.
 */
public class TablePropRenderer extends GeoEntityRenderer<TablePropEntity> {
    private static final ItemStack STACK_SPYGLASS = new ItemStack(Items.SPYGLASS);
    private static final ItemStack STACK_MILK_BUCKET = new ItemStack(Items.MILK_BUCKET);
    private static final ItemStack STACK_CHAIN = new ItemStack(Items.CHAIN);
    private static final ItemStack STACK_GOLDEN_APPLE = new ItemStack(Items.GOLDEN_APPLE);
    private static final ItemStack STACK_ENDER_PEARL = new ItemStack(Items.ENDER_PEARL);
    private static final ItemStack STACK_TOTEM = new ItemStack(Items.TOTEM_OF_UNDYING);

    private final ItemRenderer itemRenderer;
    private final BlockRenderDispatcher blockRenderer;

    public TablePropRenderer(EntityRendererProvider.Context context) {
        super(context, new TablePropModel());
        this.itemRenderer = context.getItemRenderer();
        this.blockRenderer = Minecraft.getInstance().getBlockRenderer();
    }

    @Override
    public void render(TablePropEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        int brightLight = LightTexture.pack(
                Math.max(12, LightTexture.block(packedLight)),
                LightTexture.sky(packedLight));

        RouletteItemType type = entity.getItemType();
        if (type == RouletteItemType.HANDSAW) {
            super.render(entity, entityYaw, partialTick, poseStack, bufferSource, brightLight);
            return;
        }

        renderVanillaProp(entity, type, partialTick, poseStack, bufferSource, brightLight);
    }

    private void renderVanillaProp(TablePropEntity entity, RouletteItemType type, float partialTick,
                                   PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        float time = entity.tickCount + partialTick;
        boolean using = entity.isUsing();
        boolean hovered = entity.isClientHovered() && !using;
        int useT = entity.getUseTicks();
        float yaw = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());

        float hoverY = hovered ? (0.075f + Mth.sin(time * 0.28f) * 0.022f) : 0.0f;
        float hoverScale = hovered ? 1.15f : 1.0f;

        poseStack.pushPose();
        // Align front face toward Seat 0 when yaw=180 (rot=0) and Seat 1 when yaw=0 (rot=180)
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0f - yaw));

        switch (type) {
            case SPYGLASS -> {
                // ItemDisplayContext.NONE uses vanilla's true 3D tubular brass & amethyst Spyglass model!
                poseStack.translate(0.0, (using ? 0.14 : 0.10) + hoverY, 0.0);
                if (using) {
                    poseStack.mulPose(Axis.XP.rotationDegrees(96.0f));
                    float s = 0.78f;
                    poseStack.scale(s, s, s);
                } else {
                    poseStack.mulPose(Axis.XP.rotationDegrees(hovered ? 56.0f : 74.0f));
                    poseStack.mulPose(Axis.ZP.rotationDegrees(16.0f));
                    float s = 0.64f * hoverScale;
                    poseStack.scale(s, s, s);
                }
                itemRenderer.renderStatic(STACK_SPYGLASS, ItemDisplayContext.NONE,
                        packedLight, OverlayTexture.NO_OVERLAY, poseStack, bufferSource, entity.level(), entity.getId());
            }
            case MILK_BUCKET -> {
                poseStack.translate(0.0, 0.23 + hoverY, 0.0);
                if (using && useT <= 18) {
                    float chugTilt = useT > 7 ? 32.0f + Mth.sin((useT - 7) * 1.15f) * 14.0f : useT * 4.0f;
                    poseStack.mulPose(Axis.XP.rotationDegrees(chugTilt));
                } else {
                    poseStack.mulPose(Axis.XP.rotationDegrees(hovered ? -10.0f : -18.0f));
                }
                float s = (using ? 0.56f : 0.48f) * hoverScale;
                poseStack.scale(s, s, s);
                itemRenderer.renderStatic(STACK_MILK_BUCKET, ItemDisplayContext.FIXED,
                        packedLight, OverlayTexture.NO_OVERLAY, poseStack, bufferSource, entity.level(), entity.getId());
            }
            case CHAINS -> {
                poseStack.translate(0.0, (using ? 0.22 : 0.13) + hoverY, 0.0);
                if (using) {
                    poseStack.mulPose(Axis.XP.rotationDegrees(-12.0f));
                    poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.sin(time * 0.9f) * 18.0f));
                } else {
                    poseStack.mulPose(Axis.XP.rotationDegrees(hovered ? -22.0f : -58.0f));
                    poseStack.mulPose(Axis.ZP.rotationDegrees(14.0f));
                }
                float s = (using ? 0.54f : 0.46f) * hoverScale;
                poseStack.scale(s, s, s);
                itemRenderer.renderStatic(STACK_CHAIN, ItemDisplayContext.FIXED,
                        packedLight, OverlayTexture.NO_OVERLAY, poseStack, bufferSource, entity.level(), entity.getId());
            }
            case GOLDEN_APPLE -> {
                poseStack.translate(0.0, 0.22 + hoverY, 0.0);
                if (using && useT > 7) {
                    poseStack.mulPose(Axis.XP.rotationDegrees(-10.0f));
                    poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.sin((useT - 7) * 1.65f) * 14.0f));
                } else {
                    poseStack.mulPose(Axis.XP.rotationDegrees(hovered ? -8.0f : -18.0f));
                }
                float s = (using ? 0.54f : 0.46f) * hoverScale;
                poseStack.scale(s, s, s);
                itemRenderer.renderStatic(STACK_GOLDEN_APPLE, ItemDisplayContext.FIXED,
                        packedLight, OverlayTexture.NO_OVERLAY, poseStack, bufferSource, entity.level(), entity.getId());
            }
            case ENDER_PEARL -> {
                float floatBob = using ? 0.0f : Mth.sin(time * 0.14f) * 0.022f;
                poseStack.translate(0.0, 0.22 + floatBob + hoverY, 0.0);
                poseStack.mulPose(Axis.XP.rotationDegrees(using ? 0.0f : -14.0f));
                float s = (using ? 0.54f : 0.44f) * hoverScale;
                poseStack.scale(s, s, s);
                itemRenderer.renderStatic(STACK_ENDER_PEARL, ItemDisplayContext.FIXED,
                        packedLight, OverlayTexture.NO_OVERLAY, poseStack, bufferSource, entity.level(), entity.getId());
            }
            case MINI_TOTEM -> {
                poseStack.translate(0.0, 0.23 + hoverY, 0.0);
                poseStack.mulPose(Axis.XP.rotationDegrees(using ? 0.0f : (hovered ? -6.0f : -16.0f)));
                float s = (using ? 0.58f : 0.48f) * hoverScale;
                poseStack.scale(s, s, s);
                itemRenderer.renderStatic(STACK_TOTEM, ItemDisplayContext.FIXED,
                        packedLight, OverlayTexture.NO_OVERLAY, poseStack, bufferSource, entity.level(), entity.getId());
            }
            case INVERTER -> {
                // Authentic 3D vanilla Redstone Comparator block whose torches light up & toggle on use!
                float s = (using ? 0.50f : 0.44f) * hoverScale;
                poseStack.translate(0.0, 0.005 + hoverY, 0.0);
                if (hovered) {
                    poseStack.mulPose(Axis.XP.rotationDegrees(-10.0f));
                } else if (using) {
                    poseStack.mulPose(Axis.XP.rotationDegrees(-24.0f));
                }
                poseStack.scale(s, s, s);
                poseStack.translate(-0.5, 0.0, -0.5);
                BlockState compState = Blocks.COMPARATOR.defaultBlockState()
                        .setValue(ComparatorBlock.POWERED, using && useT >= 10)
                        .setValue(ComparatorBlock.MODE, (using && useT >= 16) ? ComparatorMode.SUBTRACT : ComparatorMode.COMPARE);
                blockRenderer.renderSingleBlock(compState, poseStack, bufferSource, packedLight, OverlayTexture.NO_OVERLAY);
            }
            default -> {}
        }

        poseStack.popPose();
    }

    @Override
    protected void applyRotations(TablePropEntity animatable, PoseStack poseStack, float ageInTicks,
                                  float rotationYaw, float partialTick, float nativeScale) {
        float entityYaw = Mth.rotLerp(partialTick, animatable.yRotO, animatable.getYRot());
        super.applyRotations(animatable, poseStack, ageInTicks, entityYaw, partialTick, nativeScale);
    }
}
