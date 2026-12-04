package com.shouyun.blockshotroulette.client;

import org.lwjgl.glfw.GLFW;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import com.shouyun.blockshotroulette.network.PreMatchChoicePayload;

/**
 * Pre-breach Buckshot Roulette decision screen displayed right outside the closed Devil Door:
 * Lets the player choose whether to inject the Devil Stimulant (DEATH DUEL) or breach normally (1/3 HP stakes).
 */
public class PreMatchStimulantScreen extends Screen {
    private final BlockPos tablePos;
    private final BlockPos doorPos;
    private final String bossName;
    private final int bossMaxHp;

    private boolean decided = false;
    private int stimX, stimY, stimW, stimH;
    private int normX, normY, normW, normH;

    public PreMatchStimulantScreen(BlockPos tablePos, BlockPos doorPos, String bossName, int bossMaxHp) {
        super(Component.empty());
        this.tablePos = tablePos;
        this.doorPos = doorPos;
        this.bossName = (bossName == null || bossName.isBlank()) ? "恶魔庄家" : bossName;
        this.bossMaxHp = Math.max(4, bossMaxHp);
    }

    private void computeLayout() {
        int cardW = 192;
        int cardH = 68;
        int gap = 22;
        int totalW = cardW * 2 + gap;
        int startX = (this.width - totalW) / 2;
        int cardY = (this.height - cardH) / 2 + 22;

        stimX = startX;
        stimY = cardY;
        stimW = cardW;
        stimH = cardH;

        normX = startX + cardW + gap;
        normY = cardY;
        normW = cardW;
        normH = cardH;
    }

    private void choose(boolean useStimulant) {
        if (decided) {
            return;
        }
        decided = true;
        PacketDistributor.sendToServer(new PreMatchChoicePayload(this.tablePos, this.doorPos, useStimulant));
        if (this.minecraft != null) {
            this.minecraft.setScreen(null);
        }
    }

    private boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // Light filmic tint so the closed 3D Devil Door remains clearly visible behind the choice!
        guiGraphics.fill(0, 0, this.width, this.height, 0x58050807);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            computeLayout();
            if (inRect(mouseX, mouseY, stimX, stimY, stimW, stimH)) {
                choose(true);
                return true;
            }
            if (inRect(mouseX, mouseY, normX, normY, normW, normH)) {
                choose(false);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_1) {
            choose(true);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_2 || keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            choose(false);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g, mouseX, mouseY, partialTick);
        computeLayout();
        long now = System.currentTimeMillis();
        boolean pulse = (now / 380L) % 2L == 0L;

        // Top vintage CRT header box
        int headerW = 406;
        int hx = (this.width - headerW) / 2;
        int hy = stimY - 58;
        g.fill(hx - 4, hy - 4, hx + headerW + 4, hy + 46, 0xEE141917);
        g.fill(hx - 1, hy - 1, hx + headerW + 1, hy + 43, 0xFF476953);
        g.fill(hx, hy, hx + headerW, hy + 42, 0xEA06100A);
        for (int sy = hy + 1; sy < hy + 42; sy += 2) {
            g.fill(hx, sy, hx + headerW, sy + 1, 0x24000000);
        }
        g.drawCenteredString(this.font, "恶 魔 之 门 前 · 战 前 抉 择", this.width / 2, hy + 8, 0xFFFFE49E);
        g.drawCenteredString(this.font, "本局对手：【" + bossName + "】   ·   满压 " + bossMaxHp + " 格电荷   ·   6~8 发高危实弹",
                this.width / 2, hy + 24, 0xFFB8E8C4);

        boolean hoverStim = inRect(mouseX, mouseY, stimX, stimY, stimW, stimH);
        boolean hoverNorm = inRect(mouseX, mouseY, normX, normY, normW, normH);

        // Option 1: Inject Stimulant -> Death Duel
        int stimBorder = hoverStim ? 0xFFFF4D55 : (pulse ? 0xFFD43038 : 0xFF8C2026);
        g.fill(stimX - 3, stimY - 3, stimX + stimW + 3, stimY + stimH + 3, 0xEE160A0B);
        g.fill(stimX - 1, stimY - 1, stimX + stimW + 1, stimY + stimH + 1, stimBorder);
        g.fill(stimX, stimY, stimX + stimW, stimY + stimH, hoverStim ? 0xF0280C0E : 0xE6160708);
        g.fill(stimX, stimY, stimX + 4, stimY + stimH, 0xFFFF3844);
        g.drawCenteredString(this.font, "☠ 注射恶魔兴奋剂 [1]", stimX + stimW / 2, stimY + 11, 0xFFFF7878);
        g.drawCenteredString(this.font, "进入【死亡对决】直接踹门", stimX + stimW / 2, stimY + 26, 0xFFFFE2B8);
        g.drawCenteredString(this.font, "赢：Boss 直接死（双倍奖励）", stimX + stimW / 2, stimY + 41, 0xFF88FFB4);
        g.drawCenteredString(this.font, "输：玩家直接死亡（保背包回原位）", stimX + stimW / 2, stimY + 53, 0xFFFF9696);

        // Option 2: No Stimulant -> Normal 1/3 HP Duel
        int normBorder = hoverNorm ? 0xFF52FF9A : 0xFF3E6A4F;
        g.fill(normX - 3, normY - 3, normX + normW + 3, normY + normH + 3, 0xEE111714);
        g.fill(normX - 1, normY - 1, normX + normW + 1, normY + normH + 1, normBorder);
        g.fill(normX, normY, normX + normW, normY + normH, hoverNorm ? 0xF00E2216 : 0xE608120C);
        g.fill(normX, normY, normX + 4, normY + normH, 0xFF42F58D);
        g.drawCenteredString(this.font, "不吃兴奋剂 · 直接踹门 [2]", normX + normW / 2, normY + 11, 0xFF82FFB4);
        g.drawCenteredString(this.font, "进入【常规恶魔对决】", normX + normW / 2, normY + 26, 0xFFDCEEE2);
        g.drawCenteredString(this.font, "赢：Boss 扣除 1/3 最大生命值", normX + normW / 2, normY + 41, 0xFF9EE8B8);
        g.drawCenteredString(this.font, "输：玩家扣除 1/3 最大生命值", normX + normW / 2, normY + 53, 0xFFE8C090);

        g.drawCenteredString(this.font, "按 [ESC] 可取消本次挑战", this.width / 2, stimY + stimH + 14, 0xFF92A69A);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
