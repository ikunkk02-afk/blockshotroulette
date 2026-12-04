package com.shouyun.blockshotroulette.client;

import org.lwjgl.glfw.GLFW;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.network.PacketDistributor;

import com.shouyun.blockshotroulette.network.TableActionPayload;

/**
 * Authentic Buckshot Roulette 2-step shotgun target selector:
 * - Opens right after left-clicking the shotgun on the table (zero blur/dim over the 3D scene!)
 * - 350ms safety lock prevents accidental misfires from double-clicking or holding LMB on pickup
 * - Hovering [DEALER] vs [YOU] swings the 3D shotgun live between opponent and under-the-chin
 * - Clicking a card (or pressing ENTER) pulls the trigger; Right-click / Q / ESC safely sets the gun down
 */
public class GunTargetScreen extends Screen {
    private static final long SAFETY_LOCK_MS = 350L;

    private final BlockPos tablePos;
    private final String opponentName;
    private final boolean deathDuel;
    private final long openedAtMs;

    private boolean selectedSelf = false;
    private boolean acted = false;

    private int oppX, oppY, oppW, oppH;
    private int selfX, selfY, selfW, selfH;
    private int putX, putY, putW, putH;

    public GunTargetScreen(BlockPos tablePos, String opponentName, boolean deathDuel) {
        super(Component.empty());
        this.tablePos = tablePos;
        this.opponentName = (opponentName == null || opponentName.isBlank()) ? "DEALER" : opponentName;
        this.deathDuel = deathDuel;
        this.openedAtMs = System.currentTimeMillis();
    }

    @Override
    protected void init() {
        computeLayout();
        syncAim(false, true);
    }

    private void computeLayout() {
        int cardW = 148;
        int cardH = 38;
        int gap = 22;
        int totalW = cardW * 2 + gap;
        int startX = (this.width - totalW) / 2;
        int cardY = this.height - 116;

        oppX = startX;
        oppY = cardY;
        oppW = cardW;
        oppH = cardH;

        selfX = startX + cardW + gap;
        selfY = cardY;
        selfW = cardW;
        selfH = cardH;

        putW = 164;
        putH = 18;
        putX = (this.width - putW) / 2;
        putY = cardY + cardH + 8;
    }

    private boolean isSafetyLocked() {
        return (System.currentTimeMillis() - openedAtMs) < SAFETY_LOCK_MS;
    }

    private void syncAim(boolean aimSelf, boolean force) {
        if (!force && this.selectedSelf == aimSelf) {
            return;
        }
        this.selectedSelf = aimSelf;
        ClientGameState.setLocalAimingSelf(aimSelf);
        PacketDistributor.sendToServer(new TableActionPayload(
                this.tablePos,
                aimSelf ? TableActionPayload.ACTION_AIM_SELF : TableActionPayload.ACTION_AIM_TARGET,
                0));
        if (!force && this.minecraft != null && this.minecraft.player != null) {
            this.minecraft.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.25f, aimSelf ? 0.85f : 1.15f);
        }
    }

    private void confirmFire(boolean aimSelf) {
        if (acted || isSafetyLocked()) {
            return;
        }
        acted = true;
        ClientTableController.markGunActionSubmitted();
        ClientGameState.setLocalAimingSelf(aimSelf);
        int action = aimSelf ? TableActionPayload.ACTION_FIRE_SELF : TableActionPayload.ACTION_FIRE_TARGET;
        PacketDistributor.sendToServer(new TableActionPayload(this.tablePos, action, 0));
        if (this.minecraft != null) {
            this.minecraft.setScreen(null);
        }
    }

    private void putDownGun() {
        if (acted) {
            return;
        }
        acted = true;
        ClientTableController.markGunActionSubmitted();
        ClientGameState.setLocalAimingSelf(false);
        PacketDistributor.sendToServer(new TableActionPayload(this.tablePos, TableActionPayload.ACTION_PUT_DOWN_GUN, 0));
        if (this.minecraft != null) {
            this.minecraft.setScreen(null);
        }
    }

    private boolean inRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // Keep the live 3D shotgun aiming completely sharp and unobstructed!
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        if (inRect(mouseX, mouseY, oppX, oppY, oppW, oppH)) {
            syncAim(false, false);
        } else if (inRect(mouseX, mouseY, selfX, selfY, selfW, selfH)) {
            syncAim(true, false);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 1) {
            putDownGun();
            return true;
        }
        if (button == 0) {
            if (inRect(mouseX, mouseY, putX, putY, putW, putH)) {
                putDownGun();
                return true;
            }
            if (isSafetyLocked()) {
                return true;
            }
            if (inRect(mouseX, mouseY, oppX, oppY, oppW, oppH)) {
                syncAim(false, false);
                confirmFire(false);
                return true;
            }
            if (inRect(mouseX, mouseY, selfX, selfY, selfW, selfH)) {
                syncAim(true, false);
                confirmFire(true);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_Q) {
            putDownGun();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_W || keyCode == GLFW.GLFW_KEY_A || keyCode == GLFW.GLFW_KEY_LEFT || keyCode == GLFW.GLFW_KEY_1) {
            syncAim(false, false);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_S || keyCode == GLFW.GLFW_KEY_D || keyCode == GLFW.GLFW_KEY_RIGHT || keyCode == GLFW.GLFW_KEY_2) {
            syncAim(true, false);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER || keyCode == GLFW.GLFW_KEY_SPACE) {
            confirmFire(this.selectedSelf);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        computeLayout();
        boolean locked = isSafetyLocked();
        boolean hoverOpp = inRect(mouseX, mouseY, oppX, oppY, oppW, oppH);
        boolean hoverSelf = inRect(mouseX, mouseY, selfX, selfY, selfW, selfH);
        boolean hoverPut = inRect(mouseX, mouseY, putX, putY, putW, putH);
        if (hoverOpp) {
            syncAim(false, false);
        } else if (hoverSelf) {
            syncAim(true, false);
        }

        // Top tactical prompt above the two cards
        String banner = locked ? "保险解除中..." : "选择目标并点击开火   ·   悬停可实时切换枪口指向";
        int bw = this.font.width(banner) + 22;
        int bx = (this.width - bw) / 2;
        int by = oppY - 22;
        g.fill(bx - 1, by - 1, bx + bw + 1, by + 16, deathDuel ? 0xCC99262C : 0xCC3B5844);
        g.fill(bx, by, bx + bw, by + 15, 0xDF070E0A);
        g.drawCenteredString(this.font, banner, this.width / 2, by + 4, locked ? 0xFFFFCC77 : 0xFFD8F0DF);

        // Card 1: Opponent
        drawTargetCard(g, oppX, oppY, oppW, oppH,
                "瞄准对手 · " + opponentName,
                locked ? "防误触锁定..." : "[ 左键点击扣动扳机 ]",
                !this.selectedSelf, hoverOpp, 0xFFE53935, locked);

        // Card 2: Self
        drawTargetCard(g, selfX, selfY, selfW, selfH,
                "瞄准自己 · YOU",
                locked ? "防误触锁定..." : "空包弹保留回合 · [ 左键开火 ]",
                this.selectedSelf, hoverSelf, 0xFF3CFF88, locked);

        // Put down gun button
        int pBorder = hoverPut ? 0xFFFFD878 : 0xAA4A5C52;
        g.fill(putX - 1, putY - 1, putX + putW + 1, putY + putH + 1, pBorder);
        g.fill(putX, putY, putX + putW, putY + putH, hoverPut ? 0xE61F1B12 : 0xD0090E0B);
        g.drawCenteredString(this.font, "放下霰弹枪  [ 右键 / Q / ESC ]",
                putX + putW / 2, putY + 5, hoverPut ? 0xFFFFEEAA : 0xFFB0C0B6);
    }

    private void drawTargetCard(GuiGraphics g, int x, int y, int w, int h,
                                String title, String sub, boolean selected, boolean hovered, int accent, boolean locked) {
        int border = (selected || hovered) ? accent : 0x883D4E44;
        int bg = (selected || hovered) ? 0xEE1A1212 : 0xCC090F0B;
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, (selected || hovered) ? accent : 0x66000000);
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, border);
        g.fill(x, y, x + w, y + h, bg);
        if (selected || hovered) {
            g.fill(x, y, x + 4, y + h, accent);
            g.fill(x + w - 4, y, x + w, y + h, accent);
        }
        String label = (selected ? "▶ " : "") + title;
        g.drawCenteredString(this.font, label, x + w / 2, y + 8, (selected || hovered) ? 0xFFFFFFFF : 0xFFA4B6AA);
        g.drawCenteredString(this.font, sub, x + w / 2, y + 22, locked ? 0xFFCC9966 : ((selected || hovered) ? 0xFFE8D8B0 : 0xFF6E8076));
    }

    @Override
    public void onClose() {
        putDownGun();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
