package com.shouyun.blockshotroulette.client;

import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import com.shouyun.blockshotroulette.client.renderer.WaiverRenderer;
import com.shouyun.blockshotroulette.entity.WaiverEntity;
import com.shouyun.blockshotroulette.network.WaiverSubmitPayload;

/**
 * Pure 3D Buckshot Roulette Waiver Signing Overlay!
 * - Zero background blur & zero 2D dialog covering the screen — you look directly at the 3D signing machine on the table!
 * - Keyboard typing prints directly onto the 3D green-phosphor readout & 3D paper with typewriter key clacks.
 * - Dragging Left Mouse Button raycasts directly onto the 3D thermal paper surface to draw crimson ink strokes live in 3D!
 * - Clicking the 3D [清除重写] or [按印立契] tactile keys on the 3D machine (or pressing ENTER) triggers the 3D stamp slam!
 */
public class WaiverSignScreen extends Screen {
    // Paper signature box bounds in WaiverEntity root model-pixel coordinates
    private static final float SIG_MIN_X = -4.0f;
    private static final float SIG_MAX_X = 4.0f;
    private static final float SIG_MIN_Z = 1.6f;
    private static final float SIG_MAX_Z = 4.4f;
    private static final float PAPER_PLANE_Y = 0.82f;
    private static final float KEY_PLANE_Y = 1.38f;

    private final BlockPos tablePos;
    private final int waiverEntityId;
    private final boolean[][] pixels = new boolean[WaiverEntity.SIG_HEIGHT][WaiverEntity.SIG_WIDTH];

    private String typedName;
    private boolean drawing = false;
    private int lastDrawX = -1;
    private int lastDrawY = -1;
    private boolean hasDrawnAny = false;
    private boolean submitted = false;
    private int hoverZone = WaiverEntity.HOVER_NONE;
    private int strokeSoundCooldown = 0;

    public WaiverSignScreen(BlockPos tablePos, int waiverEntityId, String defaultName) {
        super(Component.empty());
        this.tablePos = tablePos;
        this.waiverEntityId = waiverEntityId;
        this.typedName = defaultName == null ? "" : defaultName.trim();
        if (this.typedName.length() > 14) {
            this.typedName = this.typedName.substring(0, 14);
        }
    }

    @Override
    protected void init() {
        syncLivePreviewToEntity();
    }

    @Override
    public void tick() {
        super.tick();
        if (strokeSoundCooldown > 0) {
            strokeSoundCooldown--;
        }
        syncLivePreviewToEntity();
    }

    /**
     * CRITICAL for Minecraft 1.21.1: Override renderBackground to NO-OP so vanilla never blurs
     * or darkens the 3D tabletop & 3D WaiverEntity!
     */
    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // Keep the 3D scene 100% sharp and unobstructed!
    }

    @Nullable
    private WaiverEntity findWaiverEntity() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return null;
        }
        if (this.waiverEntityId >= 0) {
            Entity byId = mc.level.getEntity(this.waiverEntityId);
            if (byId instanceof WaiverEntity w && w.isAlive()) {
                return w;
            }
        }
        for (WaiverEntity w : mc.level.getEntitiesOfClass(WaiverEntity.class, new AABB(this.tablePos).inflate(3.5))) {
            if (w.isAlive()) {
                return w;
            }
        }
        return null;
    }

    private void syncLivePreviewToEntity() {
        WaiverEntity waiver = findWaiverEntity();
        if (waiver != null && !submitted) {
            waiver.setClientLivePreview(true, this.typedName, hasDrawnAny ? encodePixelsToHex() : "", this.hoverZone);
        }
    }

    private Vec3 computeMouseWorldRay(double mouseX, double mouseY) {
        Minecraft mc = Minecraft.getInstance();
        Camera cam = mc.gameRenderer.getMainCamera();
        double ndcX = (2.0 * mouseX / Math.max(1, this.width)) - 1.0;
        double ndcY = 1.0 - (2.0 * mouseY / Math.max(1, this.height));

        double fovDeg = ClientCameraController.getCurrentRenderedFov();
        double tanHalfFov = Math.tan(Math.toRadians(fovDeg * 0.5));
        double aspect = (double) mc.getWindow().getWidth() / (double) Math.max(1, mc.getWindow().getHeight());

        Vec3 forward = new Vec3(cam.getLookVector());
        Vec3 up = new Vec3(cam.getUpVector());
        Vec3 right = new Vec3(cam.getLeftVector()).scale(-1.0);

        return forward
                .add(right.scale(ndcX * aspect * tanHalfFov))
                .add(up.scale(ndcY * tanHalfFov))
                .normalize();
    }

    private void updateHoverAndPaint(double mouseX, double mouseY, boolean paintNow) {
        Vec3 rayDir = computeMouseWorldRay(mouseX, mouseY);

        // 1. Check 3D tactile keys ([CLR] & [ENTER]) on key plane
        float[] keyHit = WaiverRenderer.raycastModelPlane(this.waiverEntityId, rayDir, KEY_PLANE_Y);
        if (!this.drawing && keyHit != null) {
            float kx = keyHit[0];
            float kz = keyHit[1];
            if (kx >= -6.1f && kx <= -2.1f && kz >= 5.5f && kz <= 8.3f) {
                this.hoverZone = WaiverEntity.HOVER_KEY_CLEAR;
                syncLivePreviewToEntity();
                return;
            }
            if (kx >= -1.7f && kx <= 6.1f && kz >= 5.5f && kz <= 8.3f) {
                this.hoverZone = WaiverEntity.HOVER_KEY_ENTER;
                syncLivePreviewToEntity();
                return;
            }
        }

        // 2. Check 3D thermal paper plane & signature box
        float[] paperHit = WaiverRenderer.raycastModelPlane(this.waiverEntityId, rayDir, PAPER_PLANE_Y);
        if (paperHit != null) {
            float px = paperHit[0];
            float pz = paperHit[1];
            boolean onPaper = (px >= -5.6f && px <= 5.6f && pz >= -5.4f && pz <= 5.4f);
            boolean inSigBox = (px >= SIG_MIN_X - 0.35f && px <= SIG_MAX_X + 0.35f
                    && pz >= SIG_MIN_Z - 0.35f && pz <= SIG_MAX_Z + 0.35f);
            this.hoverZone = (onPaper || inSigBox) ? WaiverEntity.HOVER_PAPER : WaiverEntity.HOVER_NONE;

            if (paintNow && (inSigBox || this.drawing)) {
                float uNorm = Mth.clamp((px - SIG_MIN_X) / (SIG_MAX_X - SIG_MIN_X), 0.0f, 0.999f);
                float vNorm = Mth.clamp((pz - SIG_MIN_Z) / (SIG_MAX_Z - SIG_MIN_Z), 0.0f, 0.999f);
                int gx = (int) (uNorm * WaiverEntity.SIG_WIDTH);
                int gy = (int) (vNorm * WaiverEntity.SIG_HEIGHT);
                paintGridPoint(gx, gy);
            }
        } else {
            this.hoverZone = WaiverEntity.HOVER_NONE;
        }
        syncLivePreviewToEntity();
    }

    private void paintGridPoint(int gx, int gy) {
        if (gx < 0 || gx >= WaiverEntity.SIG_WIDTH || gy < 0 || gy >= WaiverEntity.SIG_HEIGHT) {
            return;
        }
        if (lastDrawX >= 0 && lastDrawY >= 0) {
            drawLine(lastDrawX, lastDrawY, gx, gy);
        } else {
            pixels[gy][gx] = true;
        }
        lastDrawX = gx;
        lastDrawY = gy;
        hasDrawnAny = true;

        if (strokeSoundCooldown == 0 && this.minecraft != null && this.minecraft.player != null) {
            this.minecraft.player.playSound(SoundEvents.BOOK_PAGE_TURN, 0.18f, 1.65f + (gx % 3) * 0.08f);
            strokeSoundCooldown = 3;
        }
    }

    private void clearCanvas() {
        for (int y = 0; y < WaiverEntity.SIG_HEIGHT; y++) {
            for (int x = 0; x < WaiverEntity.SIG_WIDTH; x++) {
                pixels[y][x] = false;
            }
        }
        hasDrawnAny = false;
        lastDrawX = -1;
        lastDrawY = -1;
        if (this.minecraft != null && this.minecraft.player != null) {
            this.minecraft.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.45f, 0.95f);
        }
        syncLivePreviewToEntity();
    }

    private void bakeDefaultSignatureStroke() {
        // Clean cursive-style flourish across the 3D signature line if player signed via keyboard + Enter directly
        int midY = WaiverEntity.SIG_HEIGHT / 2 + 1;
        for (int x = 3; x < WaiverEntity.SIG_WIDTH - 4; x++) {
            double t = (x - 3) / (double) (WaiverEntity.SIG_WIDTH - 7);
            int y = midY + (int) Math.round(Math.sin(t * Math.PI * 3.5) * 2.4 * (1.0 - 0.35 * t));
            if (y >= 1 && y < WaiverEntity.SIG_HEIGHT - 1) {
                pixels[y][x] = true;
            }
        }
    }

    private void submitWaiver() {
        if (submitted) {
            return;
        }
        submitted = true;
        if (!hasDrawnAny) {
            bakeDefaultSignatureStroke();
        }
        String alias = this.typedName.trim();
        if (alias.isEmpty() && this.minecraft != null && this.minecraft.player != null) {
            alias = this.minecraft.player.getGameProfile().getName();
        }
        String hex = encodePixelsToHex();

        WaiverEntity waiver = findWaiverEntity();
        if (waiver != null) {
            waiver.clearClientLivePreview();
            waiver.setSignerName(alias);
            waiver.setSignatureHex(hex);
        }

        ClientCameraController.addShake(0.65f);
        PacketDistributor.sendToServer(new WaiverSubmitPayload(this.tablePos, alias, hex));
        ClientCameraController.focusOnWaiver(false);
        if (this.minecraft != null) {
            this.minecraft.setScreen(null);
        }
    }

    private String encodePixelsToHex() {
        int totalBits = WaiverEntity.SIG_WIDTH * WaiverEntity.SIG_HEIGHT;
        StringBuilder sb = new StringBuilder((totalBits + 3) / 4);
        int nibble = 0;
        int bitInNibble = 0;
        for (int y = 0; y < WaiverEntity.SIG_HEIGHT; y++) {
            for (int x = 0; x < WaiverEntity.SIG_WIDTH; x++) {
                nibble = (nibble << 1) | (pixels[y][x] ? 1 : 0);
                bitInNibble++;
                if (bitInNibble == 4) {
                    sb.append(Integer.toHexString(nibble));
                    nibble = 0;
                    bitInNibble = 0;
                }
            }
        }
        if (bitInNibble > 0) {
            nibble <<= (4 - bitInNibble);
            sb.append(Integer.toHexString(nibble));
        }
        return sb.toString();
    }

    private void drawLine(int x0, int y0, int x1, int y1) {
        int dx = Math.abs(x1 - x0);
        int dy = Math.abs(y1 - y0);
        int sx = x0 < x1 ? 1 : -1;
        int sy = y0 < y1 ? 1 : -1;
        int err = dx - dy;
        while (true) {
            if (x0 >= 0 && x0 < WaiverEntity.SIG_WIDTH && y0 >= 0 && y0 < WaiverEntity.SIG_HEIGHT) {
                pixels[y0][x0] = true;
            }
            if (x0 == x1 && y0 == y1) {
                break;
            }
            int e2 = 2 * err;
            if (e2 > -dy) {
                err -= dy;
                x0 += sx;
            }
            if (e2 < dx) {
                err += dx;
                y0 += sy;
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            updateHoverAndPaint(mouseX, mouseY, false);
            if (this.hoverZone == WaiverEntity.HOVER_KEY_CLEAR) {
                clearCanvas();
                return true;
            }
            if (this.hoverZone == WaiverEntity.HOVER_KEY_ENTER) {
                submitWaiver();
                return true;
            }
            if (this.hoverZone == WaiverEntity.HOVER_PAPER) {
                this.drawing = true;
                this.lastDrawX = -1;
                this.lastDrawY = -1;
                updateHoverAndPaint(mouseX, mouseY, true);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 0 && this.drawing) {
            updateHoverAndPaint(mouseX, mouseY, true);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) {
            this.drawing = false;
            this.lastDrawX = -1;
            this.lastDrawY = -1;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (StringUtil.isAllowedChatCharacter(codePoint) && this.typedName.length() < 14) {
            this.typedName += codePoint;
            playTypewriterClick(1.42f + (codePoint % 5) * 0.06f);
            syncLivePreviewToEntity();
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            submitWaiver();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
            if (!this.typedName.isEmpty()) {
                this.typedName = this.typedName.substring(0, this.typedName.length() - 1);
                playTypewriterClick(1.12f);
                syncLivePreviewToEntity();
            }
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_DELETE) {
            clearCanvas();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void playTypewriterClick(float pitch) {
        if (this.minecraft != null && this.minecraft.player != null) {
            this.minecraft.player.playSound(SoundEvents.COMPARATOR_CLICK, 0.38f, pitch);
            ClientCameraController.addShake(0.08f);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        updateHoverAndPaint(mouseX, mouseY, false);

        // Minimalist diegetic cursor indicator on the 3D paper / 3D keys
        if (this.hoverZone == WaiverEntity.HOVER_PAPER) {
            // Crimson fountain-pen nib crosshair
            g.fill(mouseX - 4, mouseY, mouseX + 5, mouseY + 1, 0xCCFF4D4D);
            g.fill(mouseX, mouseY - 4, mouseX + 1, mouseY + 5, 0xCCFF4D4D);
        } else if (this.hoverZone == WaiverEntity.HOVER_KEY_CLEAR || this.hoverZone == WaiverEntity.HOVER_KEY_ENTER) {
            int col = this.hoverZone == WaiverEntity.HOVER_KEY_ENTER ? 0xFFFFE082 : 0xFFA8E6CF;
            g.fill(mouseX - 5, mouseY - 5, mouseX + 6, mouseY - 4, col);
            g.fill(mouseX - 5, mouseY + 5, mouseX + 6, mouseY + 6, col);
            g.fill(mouseX - 5, mouseY - 4, mouseX - 4, mouseY + 5, col);
            g.fill(mouseX + 5, mouseY - 4, mouseX + 6, mouseY + 5, col);
        }

        // Ultra-sleek unobtrusive Buckshot bottom-margin bar (leaves the 3D table & 3D waiver 100% visible!)
        String hint = "键盘输入代号   ·   鼠标左键在 3D 契约纸上签名   ·   点击 3D [按印立契] 键或按 ENTER 生效";
        int barW = Math.min(this.width - 24, this.font.width(hint) + 28);
        int bx = (this.width - barW) / 2;
        int by = this.height - 26;
        g.fill(bx - 1, by - 1, bx + barW + 1, by + 17, 0xAA3A5743);
        g.fill(bx, by, bx + barW, by + 16, 0xD8070D09);
        g.drawCenteredString(this.font, hint, this.width / 2, by + 4, 0xFFD8EAD9);
    }

    @Override
    public void onClose() {
        // Never soft-lock if player presses ESC: cleanly stamp & confirm
        if (!submitted) {
            submitWaiver();
            return;
        }
        super.onClose();
    }

    @Override
    public void removed() {
        super.removed();
        WaiverEntity waiver = findWaiverEntity();
        if (waiver != null) {
            waiver.clearClientLivePreview();
        }
        ClientCameraController.focusOnWaiver(false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
