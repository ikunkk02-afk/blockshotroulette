package com.shouyun.blockshotroulette.client.renderer;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

import com.shouyun.blockshotroulette.client.model.WaiverModel;
import com.shouyun.blockshotroulette.entity.WaiverEntity;

/**
 * Renders the 3D Buckshot Roulette General Release of Liability signing machine,
 * captures the exact animated root bone matrix for 1:1 3D mouse raycasting, and draws
 * perspective-true 3D typography onto the aged paper, green-phosphor digital readout,
 * and 3D tactile [CLR] / [STAMP] keys!
 */
public class WaiverRenderer extends GeoEntityRenderer<WaiverEntity> {
    private static final Matrix4f LAST_ROOT_VIEW_POSE = new Matrix4f();
    private static int lastRenderedEntityId = -1;
    private static boolean hasValidRootPose = false;

    private final Matrix4f frameCapturedPose = new Matrix4f();
    private boolean frameHasPose = false;

    public WaiverRenderer(EntityRendererProvider.Context context) {
        super(context, new WaiverModel());
    }

    @Override
    protected void applyRotations(WaiverEntity animatable, PoseStack poseStack, float ageInTicks,
                                  float rotationYaw, float partialTick, float nativeScale) {
        float entityYaw = Mth.rotLerp(partialTick, animatable.yRotO, animatable.getYRot());
        super.applyRotations(animatable, poseStack, ageInTicks, entityYaw, partialTick, nativeScale);
    }

    /**
     * Unprojects a world-space camera ray (origin = 0,0,0 in camera-relative coords, dir = worldRayDir)
     * directly onto a horizontal plane (in model pixels Y) of the animated 3D waiver root bone.
     * Returns [modelPxX, modelPxZ] in [-8..+8, -9..+9], or null if not intersecting.
     */
    @Nullable
    public static float[] raycastModelPlane(int entityId, Vec3 worldRayDir, float modelPlaneY) {
        if (!hasValidRootPose || (entityId >= 0 && lastRenderedEntityId != entityId)) {
            return null;
        }
        Matrix4f inv = new Matrix4f(LAST_ROOT_VIEW_POSE);
        if (Math.abs(inv.determinant()) < 1.0e-9f) {
            return null;
        }
        inv.invert();

        Vector4f orig = new Vector4f(0.0f, 0.0f, 0.0f, 1.0f).mul(inv);
        Vector4f dir = new Vector4f((float) worldRayDir.x, (float) worldRayDir.y, (float) worldRayDir.z, 0.0f).mul(inv);
        if (Math.abs(dir.y) < 1.0e-5f) {
            return null;
        }
        float targetLocalY = modelPlaneY / 16.0f;
        float t = (targetLocalY - orig.y) / dir.y;
        if (t <= 0.01f || t > 8.0f) {
            return null;
        }
        float hitModelX = (orig.x + dir.x * t) * 16.0f;
        float hitModelZ = (orig.z + dir.z * t) * 16.0f;
        return new float[] { hitModelX, hitModelZ };
    }

    @Override
    public void renderRecursively(PoseStack poseStack, WaiverEntity animatable, GeoBone bone,
                                  RenderType renderType, MultiBufferSource bufferSource, VertexConsumer buffer,
                                  boolean isReRender, float partialTick, int packedLight, int packedOverlay, int colour) {
        if (!isReRender && "paper_sheet".equals(bone.getName())) {
            // Inside "paper_sheet" BEFORE super.renderRecursively pushes/preps paper_sheet:
            // poseStack holds the exact animated transform of parent "root"!
            frameCapturedPose.set(poseStack.last().pose());
            frameHasPose = true;
        }
        super.renderRecursively(poseStack, animatable, bone, renderType, bufferSource, buffer,
                isReRender, partialTick, packedLight, packedOverlay, colour);
    }

    @Override
    public void render(WaiverEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        this.frameHasPose = false;
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);

        if (this.frameHasPose) {
            LAST_ROOT_VIEW_POSE.set(this.frameCapturedPose);
            lastRenderedEntityId = entity.getId();
            hasValidRootPose = true;

            poseStack.pushPose();
            poseStack.last().pose().set(this.frameCapturedPose);
            render3DDiegeticTypography(entity, poseStack, bufferSource, packedLight);
            poseStack.popPose();
        }
    }

    private void render3DDiegeticTypography(WaiverEntity entity, PoseStack poseStack,
                                            MultiBufferSource bufferSource, int packedLight) {
        Font font = Minecraft.getInstance().font;
        String name = entity.getEffectiveDisplayName();
        boolean liveSigning = entity.isClientLivePreviewActive();
        boolean blinkOn = (System.currentTimeMillis() / 380L) % 2L == 0L;
        int hover = entity.getClientHoverZone();
        int fullBright = LightTexture.FULL_BRIGHT;
        int paperLight = Math.max(packedLight, LightTexture.pack(13, 13));

        // 1. Top Glowing Green-Phosphor Digital Typewriter LCD Readout (Y = 1.52px, Z = -6.95px)
        String lcdText = "> " + (name.isEmpty() ? "" : name) + (liveSigning && blinkOn ? "_" : "");
        drawFlatText(font, bufferSource, poseStack, lcdText,
                0.0f, 1.525f, -6.95f, 0.0042f, 0xFF5CFF95, fullBright, true);

        // 2. Printed Header Banner on Aged Paper (Y = 0.845px, Z = -4.25px)
        drawFlatText(font, bufferSource, poseStack, "GENERAL RELEASE OF LIABILITY",
                0.0f, 0.845f, -4.45f, 0.0028f, 0xFFEADBC0, paperLight, true);
        drawFlatText(font, bufferSource, poseStack, "生 死 状 · 免 责 协 议",
                0.0f, 0.845f, -3.72f, 0.0025f, 0xFFD4AC74, paperLight, true);

        // 3. Printed Clauses on Paper
        drawFlatText(font, bufferSource, poseStack, "本人自愿参与本场恶魔轮盘对局，",
                0.0f, 0.845f, -2.55f, 0.0026f, 0xFF3A2C20, paperLight, false);
        drawFlatText(font, bufferSource, poseStack, "生死有命，一切后果自负。",
                0.0f, 0.845f, -1.75f, 0.0026f, 0xFF3A2C20, paperLight, false);

        // 4. Punched / Typed Challenger Alias on Paper Name Slot (Z = -0.35px)
        String paperName = "代号: " + (name.isEmpty() ? "________" : name);
        drawFlatText(font, bufferSource, poseStack, paperName,
                0.0f, 0.845f, -0.38f, 0.0033f, 0xFF1E1610, paperLight, true);

        // 5. Signature Prompt right above Signature Box (Z = +0.92px)
        int sigHintCol = hover == WaiverEntity.HOVER_PAPER ? 0xFFB81D24 : 0xFF6E2222;
        drawFlatText(font, bufferSource, poseStack,
                liveSigning ? "▼ 鼠标左键直接在下方纸面手写签名 ▼" : "SIGNATURE / 签字确认栏",
                0.0f, 0.845f, 0.92f, 0.0023f, sigHintCol, paperLight, true);

        // 6. 3D Tactile [CLR / 重写] Keycap Label (X = -4.1px, Y = 1.37px, Z = 6.9px)
        int clrCol = hover == WaiverEntity.HOVER_KEY_CLEAR ? 0xFFFFF0A8 : 0xFFD4DCE0;
        drawFlatText(font, bufferSource, poseStack,
                hover == WaiverEntity.HOVER_KEY_CLEAR ? "[ 清除 ]" : "清除重写",
                -4.1f, 1.375f, 6.90f, 0.0031f, clrCol, fullBright, true);

        // 7. 3D Tactile [ENTER / 按印立契] Keycap Label (X = +2.2px, Y = 1.42px, Z = 6.9px)
        int enterCol = hover == WaiverEntity.HOVER_KEY_ENTER ? 0xFFFFFFB0 : 0xFFFFE4C4;
        drawFlatText(font, bufferSource, poseStack,
                hover == WaiverEntity.HOVER_KEY_ENTER ? "▶ 按印立契 ◀" : "按印立契 [ENTER]",
                2.2f, 1.425f, 6.90f, 0.0032f, enterCol, fullBright, true);
    }

    private void drawFlatText(Font font, MultiBufferSource bufferSource, PoseStack poseStack,
                              String text, float modelX, float modelY, float modelZ,
                              float scale, int argbColor, int packedLight, boolean centered) {
        poseStack.pushPose();
        poseStack.translate(modelX / 16.0f, modelY / 16.0f, modelZ / 16.0f);
        poseStack.mulPose(Axis.XP.rotationDegrees(90.0f));
        poseStack.scale(scale, scale, scale);
        float drawX = centered ? -font.width(text) / 2.0f : -56.0f;
        float drawY = -font.lineHeight / 2.0f;
        font.drawInBatch(text, drawX, drawY, argbColor, false,
                poseStack.last().pose(), bufferSource, Font.DisplayMode.NORMAL, 0, packedLight);
        poseStack.popPose();
    }
}
