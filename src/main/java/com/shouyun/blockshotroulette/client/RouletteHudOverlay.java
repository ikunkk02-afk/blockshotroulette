package com.shouyun.blockshotroulette.client;

import java.util.Set;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import com.shouyun.blockshotroulette.game.GamePhase;
import com.shouyun.blockshotroulette.network.TableHudSyncPayload;

/**
 * Buckshot Roulette industrial CRT HUD & Screen VFX:
 * - Suppresses vanilla hotbar/hearts/crosshair while seated at the table
 * - Dynamic top retro CRT scoreboard supporting 6..10 high-pressure HP cells + Death Duel badge
 * - Dedicated bottom-center Vintage CRT Television Typewriter prompt box (replaces chat messages!)
 * - Rich screen VFX: CRT scanlines, low-HP crimson heartbeat vignette, Death Duel overdrive border,
 *   ballistic chromatic glitch tear bars, muzzle bloom, and defibrillator pitch-black smash-cut!
 */
public final class RouletteHudOverlay {
    private static final Set<ResourceLocation> HIDDEN_VANILLA_LAYERS = Set.of(
            VanillaGuiLayers.HOTBAR,
            VanillaGuiLayers.CROSSHAIR,
            VanillaGuiLayers.PLAYER_HEALTH,
            VanillaGuiLayers.ARMOR_LEVEL,
            VanillaGuiLayers.FOOD_LEVEL,
            VanillaGuiLayers.EXPERIENCE_BAR,
            VanillaGuiLayers.EXPERIENCE_LEVEL,
            VanillaGuiLayers.SELECTED_ITEM_NAME
    );

    private RouletteHudOverlay() {}

    public static void onRenderVanillaLayer(RenderGuiLayerEvent.Pre event) {
        if (ClientCameraController.isCinematicViewActive() && HIDDEN_VANILLA_LAYERS.contains(event.getName())) {
            event.setCanceled(true);
        }
    }

    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || ClientCameraController.isReplayPlayback(mc)) {
            return;
        }
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        Font font = mc.font;
        long nowMs = System.currentTimeMillis();

        TableHudSyncPayload hud = ClientGameState.getHud();
        boolean cinematic = ClientCameraController.isCinematicViewActive();

        // 1. Filmic CRT vignette, edge scanlines, low-HP crimson heartbeat & Death Duel overdrive VFX
        if (cinematic || ClientGameState.getCrimsonPulse() > 0.01f || ClientGameState.getChromaticGlitch() > 0.01f) {
            drawScreenVfx(graphics, width, height, hud, cinematic, nowMs);
        }

        boolean showHudForScreen = (mc.screen == null || mc.screen instanceof GunTargetScreen);
        if (hud != null && showHudForScreen) {
            GamePhase phase = GamePhase.byOrdinal(hud.phaseOrdinal());
            boolean myTurn = ClientGameState.isLocalPlayersTurn();

            // 2. Top Retro CRT Life Monitor Panel (hidden during intro & 3D waiver ceremony for pure immersion)
            if (phase != GamePhase.INTRO_CUTSCENE && phase != GamePhase.WAIVER_SIGNING) {
                drawCrtScoreboard(graphics, font, width, hud, phase, nowMs);
            }

            // 3. Visual 2D Red/Blue Shell Strip stacked cleanly ABOVE the bottom CRT TV box during SHOW_SHELLS
            if (phase == GamePhase.SHOW_SHELLS) {
                drawShellRevealStrip(graphics, font, width, height, hud.liveCount(), hud.blankCount());
            }

            // 4. Private Spyglass Peek Indicator (tucked cleanly below scoreboard & pills)
            if (hud.peekedShell() == 1 || hud.peekedShell() == 2) {
                boolean live = hud.peekedShell() == 1;
                int pw = 176;
                int px = (width - pw) / 2;
                int py = 74;
                int border = live ? 0xFFE53935 : 0xFF29B6F6;
                graphics.fill(px - 2, py - 2, px + pw + 2, py + 21, 0xEE101412);
                graphics.fill(px - 1, py - 1, px + pw + 1, py + 20, border);
                graphics.fill(px, py, px + pw, py + 19, 0xE6080E0B);
                drawShellIcon(graphics, px + 8, py + 3, live);
                graphics.drawString(font,
                        live ? "膛内窥探：实弹（红）！" : "膛内窥探：空包弹（蓝）",
                        px + 25, py + 6, live ? 0xFFFF7070 : 0xFF6AE0FF, true);
            }

            // 5. Minimalist Buckshot Reticle & Sleek Tactical Hover Card during TURN_IDLE
            if (cinematic && myTurn && phase == GamePhase.TURN_IDLE) {
                boolean active = ClientGameState.isHoveringInteractable();
                drawMinimalReticle(graphics, width / 2, height / 2, active, hud.deathDuel());

                String title = ClientGameState.getHoveredTitle();
                String sub = ClientGameState.getHoveredSub();
                if (!title.isEmpty()) {
                    drawHoverCard(graphics, font, width / 2, height / 2 + 18, title, sub, hud.deathDuel());
                }
            }

            // 6. Fallback Target Selection Cards (skipped when interactive GunTargetScreen is open)
            if (cinematic && myTurn && phase == GamePhase.HOLDING_GUN && !(mc.screen instanceof GunTargetScreen)) {
                boolean aimSelf = ClientGameState.isLocalAimingSelf();
                int cy = height - 92;
                drawChoiceBox(graphics, font, width / 2 - 130, cy, 120, 26,
                        "DEALER · 对手", !aimSelf, 0xFFE53935);
                drawChoiceBox(graphics, font, width / 2 + 10, cy, 120, 26,
                        "YOU · 自己", aimSelf, 0xFF3CFF88);
            }

            // 7. Bottom-Center Vintage CRT Television Typewriter Prompt Box (all match notices!)
            String crtText = ClientGameState.getCrtVisibleText();
            if (!crtText.isEmpty()) {
                drawVintageCrtPromptBox(graphics, font, width, height, crtText, hud.deathDuel(), nowMs);
            }
        }

        // 8. Fullscreen color flash (muzzle bloom / spyglass / totem / stimulant / victory / defeat)
        float flashAlpha = ClientGameState.getFlashAlpha();
        if (flashAlpha > 0.01f) {
            int argb = ((int) (Mth.clamp(flashAlpha, 0.0f, 1.0f) * 255) << 24) | ClientGameState.getFlashColor();
            graphics.fill(0, 0, width, height, argb);
        }

        // 9. Iconic Buckshot Roulette pitch-black hit blackout & defibrillator text
        float blackout = ClientGameState.getBlackoutAlpha();
        if (blackout > 0.01f) {
            int argb = ((int) (Mth.clamp(blackout, 0.0f, 1.0f) * 255) << 24);
            graphics.fill(0, 0, width, height, argb);
            if (ClientGameState.isDefibChargingTextVisible()) {
                int ticks = ClientGameState.getBlackoutSequenceTicks();
                if ((ticks / 3) % 2 == 0) {
                    graphics.drawCenteredString(font, "DEFIBRILLATOR CHARGING...", width / 2, height / 2 - 4, 0xFF39D353);
                }
            }
        }
    }

    private static void drawScreenVfx(GuiGraphics g, int w, int h, TableHudSyncPayload hud, boolean cinematic, long nowMs) {
        if (cinematic) {
            // Filmic dark edge framing + subtle CRT edge scanlines
            int bar = Math.max(8, h / 32);
            g.fill(0, 0, w, bar, 0x88000000);
            g.fill(0, h - bar, w, h, 0x88000000);
            int side = Math.max(14, w / 28);
            g.fill(0, bar, side, h - bar, 0x48000000);
            g.fill(w - side, bar, w, h - bar, 0x48000000);
            // Very subtle phosphor scanlines along top/bottom cinematic margins
            for (int sy = 0; sy < h; sy += 4) {
                g.fill(0, sy, w, sy + 1, 0x10000000);
            }
        }

        // Low-HP crimson heartbeat + Opponent-aiming dread + Stimulant/Hit crimson edge pulse
        float danger = ClientGameState.getCrimsonPulse();
        float dread = ClientCameraController.getDreadRamp();
        boolean deathDuel = hud != null && hud.deathDuel();
        if (hud != null && hud.localSeat() >= 0) {
            int myHp = hud.localSeat() == 0 ? hud.seat0Hp() : hud.seat1Hp();
            GamePhase phase = GamePhase.byOrdinal(hud.phaseOrdinal());
            if (phase != GamePhase.WAITING && phase != GamePhase.MATCH_OVER && myHp > 0 && myHp <= 2) {
                float beat = (float) Math.pow(Math.max(0.0, Math.sin(nowMs * 0.0085)), 4.0);
                danger = Math.max(danger, 0.25f + beat * 0.45f);
            }
        }
        if (dread > 0.05f) {
            float beat = (float) Math.pow(Math.max(0.0, Math.sin(nowMs * 0.011)), 2.0);
            danger = Math.max(danger, dread * (0.28f + beat * 0.32f));
        }
        if (deathDuel && cinematic) {
            float pulse = 0.5f + 0.5f * (float) Math.sin(nowMs * 0.006);
            danger = Math.max(danger, 0.18f + pulse * 0.14f);
            // Pulsing Death Duel corner tactical warning brackets
            int cCol = ((int) ((0.45f + 0.4f * pulse) * 255) << 24) | 0xFF2E38;
            int len = 18;
            int pad = 10;
            g.fill(pad, pad, pad + len, pad + 2, cCol);
            g.fill(pad, pad, pad + 2, pad + len, cCol);
            g.fill(w - pad - len, pad, w - pad, pad + 2, cCol);
            g.fill(w - pad - 2, pad, w - pad, pad + len, cCol);
            g.fill(pad, h - pad - 2, pad + len, h - pad, cCol);
            g.fill(pad, h - pad - len, pad + 2, h - pad, cCol);
            g.fill(w - pad - len, h - pad - 2, w - pad, h - pad, cCol);
            g.fill(w - pad - 2, h - pad - len, w - pad, h - pad, cCol);
        }

        if (danger > 0.02f) {
            int alpha = (int) (Mth.clamp(danger, 0.0f, 1.0f) * 120);
            int topCol = (alpha << 24) | 0x990A10;
            int clear = 0x00990A10;
            int band = Math.max(24, h / 7);
            g.fillGradient(0, 0, w, band, topCol, clear);
            g.fillGradient(0, h - band, w, h, clear, topCol);
            int sideBand = Math.max(20, w / 16);
            g.fill(0, 0, sideBand, h, ((alpha / 2) << 24) | 0x88080C);
            g.fill(w - sideBand, 0, w, h, ((alpha / 2) << 24) | 0x88080C);
        }

        // Ballistic / Stimulant / Electric CRT Chromatic Glitch Tear Bars
        float glitch = ClientGameState.getChromaticGlitch();
        if (glitch > 0.04f) {
            int bars = 4 + (int) (glitch * 6);
            long seed = nowMs / 35L;
            for (int i = 0; i < bars; i++) {
                long hash = (seed * 1103515245L + i * 12345L) & 0x7FFFFFFFL;
                int gy = (int) (hash % Math.max(1, h - 6));
                int gh = 1 + (int) ((hash >> 7) % 4);
                int a = (int) (Mth.clamp(glitch, 0.0f, 1.0f) * 95);
                int col = (i % 3 == 0) ? ((a << 24) | 0xFF3A44)
                        : (i % 3 == 1 ? ((a << 24) | 0x42FF96) : ((a << 24) | 0x52D6FF));
                g.fill(0, gy, w, gy + gh, col);
            }
        }
    }

    private static void drawVintageCrtPromptBox(GuiGraphics g, Font font, int screenW, int screenH,
                                                String visibleText, boolean deathDuel, long nowMs) {
        String fullText = ClientGameState.getCrtFullText();
        int maxInnerW = Math.min(screenW - 56, 420);
        int textW = Math.max(font.width(fullText) + 18, 250);
        int innerW = Mth.clamp(textW + 16, 260, maxInnerW);
        int innerH = 26;
        int bx = (screenW - innerW) / 2;
        int by = screenH - 42;

        // 1. Chunky vintage CRT television outer bakelite/steel cabinet housing
        int outerFrame = 0xF0151917;
        int midBezel = deathDuel ? 0xFF6B1E22 : 0xFF2D3C33;
        int innerRim = deathDuel ? 0xFFAA3036 : 0xFF476953;
        g.fill(bx - 6, by - 5, bx + innerW + 6, by + innerH + 6, outerFrame);
        g.fill(bx - 4, by - 3, bx + innerW + 4, by + innerH + 4, midBezel);
        g.fill(bx - 1, by - 1, bx + innerW + 1, by + innerH + 1, innerRim);

        // Corner industrial screws on the TV bezel
        g.fill(bx - 5, by - 4, bx - 3, by - 2, 0xFF56605A);
        g.fill(bx + innerW + 3, by - 4, bx + innerW + 5, by - 2, 0xFF56605A);
        g.fill(bx - 5, by + innerH + 3, bx - 3, by + innerH + 5, 0xFF56605A);
        g.fill(bx + innerW + 3, by + innerH + 3, bx + innerW + 5, by + innerH + 5, 0xFF56605A);

        // 2. Dark curved phosphor glass background
        int glassBg = deathDuel ? 0xEE140708 : 0xEE06100A;
        g.fill(bx, by, bx + innerW, by + innerH, glassBg);

        // Top glass specular reflection line
        g.fill(bx + 2, by + 1, bx + innerW - 2, by + 2, deathDuel ? 0x28FF7070 : 0x246EFFA8);

        // 3. Vintage CRT horizontal scanlines + slow rolling vertical refresh hum bar
        for (int sy = by + 1; sy < by + innerH; sy += 2) {
            g.fill(bx, sy, bx + innerW, sy + 1, 0x28000000);
        }
        int humY = by + (int) ((nowMs / 45L) % innerH);
        g.fill(bx, humY, bx + innerW, Math.min(by + innerH, humY + 2), deathDuel ? 0x18FF5050 : 0x1655FF99);

        // 4. Brief TV channel-switch static snow burst when a new prompt arrives
        float burst = ClientGameState.getCrtStaticBurst();
        if (burst > 0.05f) {
            int sa = (int) (Mth.clamp(burst, 0.0f, 1.0f) * 110);
            int staticCol = (sa << 24) | (deathDuel ? 0xFF9999 : 0xA8FFCC);
            int snowY = by + (int) ((nowMs / 17L) % Math.max(1, innerH - 3));
            g.fill(bx + 1, snowY, bx + innerW - 1, snowY + 2, staticCol);
            g.fill(bx + 1, by, bx + innerW - 1, by + innerH, ((sa / 4) << 24) | 0xFFFFFF);
        }

        // 5. Tiny TV power LED & channel indicator strip at top-left of bezel
        boolean ledPulse = (nowMs / 420L) % 2L == 0L;
        int ledCol = deathDuel ? (ledPulse ? 0xFFFF3344 : 0xFF881820) : (ledPulse ? 0xFF42FF88 : 0xFF1F7A42);
        g.fill(bx + 4, by + 4, bx + 7, by + 7, ledCol);

        // 6. Typewriter phosphor text + blinking solid block cursor
        int textColor = resolveCrtTextColor(fullText, deathDuel);
        boolean cursorOn = ClientGameState.isCrtTyping() || ((nowMs / 360L) % 2L == 0L);
        String rendered = visibleText + (cursorOn ? " ▌" : "  ");
        // Trim from left if ultra-long so it never spills outside the TV glass
        if (font.width(rendered) > innerW - 22) {
            rendered = font.plainSubstrByWidth(rendered, innerW - 24);
        }
        g.drawCenteredString(font, rendered, screenW / 2 + 2, by + 9, textColor);
    }

    private static int resolveCrtTextColor(String text, boolean deathDuel) {
        if (deathDuel || text.contains("实弹") || text.contains("死亡") || text.contains("手锯") || text.contains("失败") || text.contains("眉心")) {
            return 0xFFFF8A78;
        }
        if (text.contains("空包弹") || text.contains("牛奶桶")) {
            return 0xFF7CE0FF;
        }
        if (text.contains("胜") || text.contains("图腾") || text.contains("金苹果")) {
            return 0xFF78FFB0;
        }
        return 0xFFB8F5C8;
    }

    private static void drawCrtScoreboard(GuiGraphics g, Font font, int screenW, TableHudSyncPayload hud, GamePhase phase, long nowMs) {
        int maxHp = Math.max(1, hud.maxHp());
        // Dynamically size cell width & scoreboard width to cleanly fit 6..10 high-pressure HP cells!
        int cellW = maxHp <= 6 ? 12 : (maxHp <= 8 ? 10 : 8);
        int gap = maxHp <= 8 ? 3 : 2;
        int cellsSpan = maxHp * cellW + Math.max(0, maxHp - 1) * gap;
        int sideW = Math.max(122, cellsSpan + 22);
        int centerW = 68;
        int barW = sideW * 2 + centerW;
        int barH = 44;
        int bx = (screenW - barW) / 2;
        int by = 8;
        boolean deathDuel = hud.deathDuel();

        // Heavy dark-steel outer housing + inner phosphor CRT screen
        g.fill(bx - 4, by - 4, bx + barW + 4, by + barH + 4, 0xF0151A17);
        g.fill(bx - 1, by - 1, bx + barW + 1, by + barH + 1, deathDuel ? 0xFFAA2E34 : 0xFF3B5A45);
        g.fill(bx, by, bx + barW, by + barH, deathDuel ? 0xEA120708 : 0xEA06110B);

        // Subtle CRT scanlines across the glass
        for (int sy = by + 1; sy < by + barH; sy += 2) {
            g.fill(bx, sy, bx + barW, sy + 1, 0x24000000);
        }

        boolean activeMatch = phase != GamePhase.WAITING && phase != GamePhase.MATCH_OVER;
        boolean turn0 = activeMatch && hud.activeTurnSeat() == 0;
        boolean turn1 = activeMatch && hud.activeTurnSeat() == 1;

        // Active-turn top glow strips
        if (turn0) {
            g.fill(bx + 2, by + 1, bx + sideW - 2, by + 3, 0xFF3CFF88);
        } else if (turn1) {
            g.fill(bx + barW - sideW + 2, by + 1, bx + barW - 2, by + 3, 0xFFFF4D4D);
        }

        // Names
        g.drawString(font, hud.seat0Name(), bx + 10, by + 7, turn0 ? 0xFF74FFAC : 0xFF83A08C, true);
        int rightW = font.width(hud.seat1Name());
        g.drawString(font, hud.seat1Name(), bx + barW - 10 - rightW, by + 7, turn1 ? 0xFFFF7272 : 0xFF83A08C, true);

        // Tall phosphor electric-charge HP cells
        drawChargeCells(g, bx + 10, by + 21, hud.seat0Hp(), maxHp, cellW, gap, 0xFF3CFF88, 0xFF144225, false);
        drawChargeCells(g, bx + barW - 10, by + 21, hud.seat1Hp(), maxHp, cellW, gap, 0xFFFF4D4D, 0xFF451616, true);

        // Center chamber counter divider
        int midX = screenW / 2;
        g.fill(midX - centerW / 2, by + 5, midX - centerW / 2 + 1, by + barH - 5, deathDuel ? 0x77AA3036 : 0x663A5944);
        g.fill(midX + centerW / 2 - 1, by + 5, midX + centerW / 2, by + barH - 5, deathDuel ? 0x77AA3036 : 0x663A5944);
        g.drawCenteredString(font, "弹仓余弹", midX, by + 7, deathDuel ? 0xFFFF9696 : 0xFF84A890);
        g.drawCenteredString(font, String.valueOf(hud.remainingShells()), midX, by + 22, 0xFFEBF7EE);

        // Mode ribbon & status pills neatly tucked under the CRT monitor
        int pillY = by + barH + 5;
        if (deathDuel) {
            boolean blink = (nowMs / 350L) % 2L == 0L;
            String modeTag = "☠ 死亡对决 · 一命定生死";
            int mw = font.width(modeTag) + 14;
            g.fill(midX - mw / 2 - 1, pillY - 1, midX + mw / 2 + 1, pillY + 14, blink ? 0xFFFF3844 : 0xFF881E24);
            g.fill(midX - mw / 2, pillY, midX + mw / 2, pillY + 13, 0xE01A0708);
            g.drawCenteredString(font, modeTag, midX, pillY + 3, 0xFFFFD8D8);
        } else if (hud.sawedOff()) {
            drawPill(g, font, midX - 34, pillY, 68, "锯短 x2", 0xFFD93838);
        }
        if (deathDuel && hud.sawedOff()) {
            drawPill(g, font, midX - 34, pillY + 16, 68, "锯短 x2", 0xFFD93838);
        }
        if (hud.seat0Totem()) {
            drawPill(g, font, bx, pillY, 46, "图腾盾", 0xFFD9A726);
        }
        if (hud.handcuffedSeat() == 0) {
            drawPill(g, font, bx + (hud.seat0Totem() ? 50 : 0), pillY, 46, "被锁链", 0xFF7D8A94);
        }
        if (hud.seat1Totem()) {
            drawPill(g, font, bx + barW - 46, pillY, 46, "图腾盾", 0xFFD9A726);
        }
        if (hud.handcuffedSeat() == 1) {
            drawPill(g, font, bx + barW - (hud.seat1Totem() ? 96 : 46), pillY, 46, "被锁链", 0xFF7D8A94);
        }
    }

    private static void drawChargeCells(GuiGraphics g, int anchorX, int y, int hp, int maxHp,
                                        int cellW, int gap, int litColor, int dimBorder, boolean rightAligned) {
        int cellH = 15;
        int totalW = maxHp * cellW + Math.max(0, maxHp - 1) * gap;
        int startX = rightAligned ? anchorX - totalW : anchorX;
        for (int i = 0; i < maxHp; i++) {
            int cx = startX + i * (cellW + gap);
            boolean filled = i < hp;
            g.fill(cx, y, cx + cellW, y + cellH, filled ? dimBorder : 0xFF152019);
            g.fill(cx + 1, y + 1, cx + cellW - 1, y + cellH - 1, 0xFF0A120D);
            if (filled) {
                g.fill(cx + 2, y + 2, cx + cellW - 2, y + cellH - 2, litColor);
                g.fill(cx + 2, y + 2, cx + cellW - 2, y + 4, 0x88FFFFFF);
            }
        }
    }

    private static void drawShellRevealStrip(GuiGraphics g, Font font, int screenW, int screenH, int liveCount, int blankCount) {
        int total = Math.max(1, liveCount + blankCount);
        int iconStep = 18;
        int boxW = Math.max(216, total * iconStep + 52);
        int boxH = 44;
        int bx = (screenW - boxW) / 2;
        int by = screenH - 96;

        g.fill(bx - 2, by - 2, bx + boxW + 2, by + boxH + 2, 0xEE181D1A);
        g.fill(bx - 1, by - 1, bx + boxW + 1, by + boxH + 1, 0xFF476350);
        g.fill(bx, by, bx + boxW, by + boxH, 0xEA08100C);

        g.drawCenteredString(font, "实弹 ×" + liveCount + "    |    空包弹 ×" + blankCount,
                screenW / 2, by + 6, 0xFFEAF2EC);

        int shellsW = total * iconStep - 6;
        int sx = (screenW - shellsW) / 2;
        int sy = by + 22;
        for (int i = 0; i < liveCount; i++) {
            drawShellIcon(g, sx + i * iconStep, sy, true);
        }
        for (int i = 0; i < blankCount; i++) {
            drawShellIcon(g, sx + (liveCount + i) * iconStep, sy, false);
        }
    }

    private static void drawShellIcon(GuiGraphics g, int x, int y, boolean live) {
        int body = live ? 0xFFE03131 : 0xFF2E86DE;
        int hi = live ? 0xFFFF7675 : 0xFF74B9FF;
        g.fill(x - 1, y - 1, x + 11, y + 13, 0xFF0A0A0A);
        g.fill(x, y, x + 10, y + 8, body);
        g.fill(x + 2, y + 1, x + 4, y + 7, hi);
        g.fill(x, y + 8, x + 10, y + 12, 0xFFD4A742);
        g.fill(x + 2, y + 9, x + 4, y + 11, 0xFFF7E092);
    }

    private static void drawHoverCard(GuiGraphics g, Font font, int cx, int topY, String title, String sub, boolean deathDuel) {
        int w = Math.max(font.width(title), font.width(sub)) + 22;
        int h = sub.isEmpty() ? 18 : 30;
        int x = cx - w / 2;
        int accent = deathDuel ? 0xFFFF4D55 : 0xFF42F58D;
        g.fill(x - 1, topY - 1, x + w + 1, topY + h + 1, deathDuel ? 0xAA88282D : 0xAA3A5743);
        g.fill(x, topY, x + w, topY + h, 0xE208100C);
        g.fill(x, topY, x + 3, topY + h, accent);
        g.drawString(font, title, x + 9, topY + 5, 0xFFFFEE99, true);
        if (!sub.isEmpty()) {
            g.drawString(font, sub, x + 9, topY + 17, 0xFFB8C8BE, false);
        }
    }

    private static void drawPill(GuiGraphics g, Font font, int x, int y, int w, String text, int borderCol) {
        g.fill(x, y, x + w, y + 13, 0xD40A0E0C);
        g.fill(x, y, x + 2, y + 13, borderCol);
        g.drawCenteredString(font, text, x + w / 2 + 1, y + 3, 0xFFEAEFEA);
    }

    private static void drawMinimalReticle(GuiGraphics g, int cx, int cy, boolean active, boolean deathDuel) {
        int col = active ? (deathDuel ? 0xFFFF6666 : 0xFF6EFFA8) : 0xCCFFFFFF;
        g.fill(cx - 1, cy - 1, cx + 1, cy + 1, col);
        if (active) {
            int r = 7;
            g.fill(cx - r, cy - r, cx - r + 4, cy - r + 1, col);
            g.fill(cx - r, cy - r, cx - r + 1, cy - r + 4, col);
            g.fill(cx + r - 4, cy - r, cx + r, cy - r + 1, col);
            g.fill(cx + r - 1, cy - r, cx + r, cy - r + 4, col);
            g.fill(cx - r, cy + r - 1, cx - r + 4, cy + r, col);
            g.fill(cx - r, cy + r - 4, cx - r + 1, cy + r, col);
            g.fill(cx + r - 4, cy + r - 1, cx + r, cy + r, col);
            g.fill(cx + r - 1, cy + r - 4, cx + r, cy + r, col);
        }
    }

    private static void drawChoiceBox(GuiGraphics g, Font font, int x, int y, int w, int h, String label, boolean selected, int accent) {
        int border = selected ? accent : 0x8839483E;
        int bg = selected ? 0xEA191313 : 0xC4090E0B;
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, selected ? accent : 0x66000000);
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, border);
        g.fill(x, y, x + w, y + h, bg);
        if (selected) {
            g.fill(x, y, x + 4, y + h, accent);
        }
        String text = (selected ? "▶ " : "") + label;
        g.drawCenteredString(font, text, x + w / 2, y + (h - 8) / 2, selected ? 0xFFFFFFFF : 0xFF88988E);
    }
}
