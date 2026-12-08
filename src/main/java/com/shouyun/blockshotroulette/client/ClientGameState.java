package com.shouyun.blockshotroulette.client;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import com.shouyun.blockshotroulette.game.GamePhase;
import com.shouyun.blockshotroulette.network.TableHudSyncPayload;

/**
 * Holds client-side synchronized match state, 3D hover target, aiming preview, and Buckshot Roulette
 * defibrillator blackout / flash state.
 */
public final class ClientGameState {
    @Nullable
    private static TableHudSyncPayload latestHud;
    private static long lastHudUpdateMs = 0L;

    private static String hoveredTitle = "";
    private static String hoveredSub = "";
    @Nullable
    private static Vec3 hoveredWorldPos = null;
    private static boolean hoveringInteractable = false;
    private static boolean localAimingSelf = false;

    // Buckshot Roulette hit blackout & defibrillator electric wakeup lurch sequence
    private static int blackoutSequenceTicks = 0; // 42 -> 0
    private static int flashColor = 0;
    private static float flashAlpha = 0.0f;
    private static float fovImpulse = 0.0f;
    private static float wakeupLurch = 0.0f; // 1.0 right at paddle shock -> 0.0 as player gasps upright

    // Rich CRT screen VFX & vintage TV typewriter ticker state
    private static float chromaticGlitch = 0.0f;
    private static float crimsonPulse = 0.0f;
    private static float crtStaticBurst = 0.0f;
    private static int lastMessageSeq = -1;
    private static String crtFullText = "";
    private static long crtRevealStartMs = 0L;
    private static int crtLastTypedChars = 0;

    private ClientGameState() {}

    public static void updateHud(TableHudSyncPayload payload) {
        if (ClientCameraController.isReplayPlayback(Minecraft.getInstance())) {
            clearMatchState();
            return;
        }
        latestHud = payload;
        lastHudUpdateMs = System.currentTimeMillis();
        String msg = payload.statusMessage() == null ? "" : payload.statusMessage();
        if (payload.messageSeq() != lastMessageSeq || !msg.equals(crtFullText)) {
            lastMessageSeq = payload.messageSeq();
            crtFullText = msg;
            crtRevealStartMs = lastHudUpdateMs;
            crtLastTypedChars = 0;
            crtStaticBurst = Math.max(crtStaticBurst, 0.72f);
        }
    }

    public static void clearMatchState() {
        latestHud = null;
        lastHudUpdateMs = 0L;
        hoveredTitle = "";
        hoveredSub = "";
        hoveredWorldPos = null;
        hoveringInteractable = false;
        localAimingSelf = false;
        blackoutSequenceTicks = 0;
        flashAlpha = 0.0f;
        fovImpulse = 0.0f;
        wakeupLurch = 0.0f;
        chromaticGlitch = 0.0f;
        crimsonPulse = 0.0f;
        crtStaticBurst = 0.0f;
        lastMessageSeq = -1;
        crtFullText = "";
        crtRevealStartMs = 0L;
        crtLastTypedChars = 0;
    }

    @Nullable
    public static TableHudSyncPayload getHud() {
        if (ClientCameraController.isReplayPlayback(Minecraft.getInstance())) {
            return null;
        }
        if (latestHud == null || System.currentTimeMillis() - lastHudUpdateMs > 4000L) {
            return null;
        }
        return latestHud;
    }

    public static boolean isSeatedInMatch() {
        TableHudSyncPayload hud = getHud();
        return hud != null && hud.localSeat() >= 0;
    }

    public static GamePhase getPhase() {
        TableHudSyncPayload hud = getHud();
        return hud == null ? GamePhase.WAITING : GamePhase.byOrdinal(hud.phaseOrdinal());
    }

    @Nullable
    public static BlockPos getActiveTablePos() {
        TableHudSyncPayload hud = getHud();
        return hud == null ? null : hud.tablePos();
    }

    public static boolean isLocalPlayersTurn() {
        TableHudSyncPayload hud = getHud();
        return hud != null && hud.localSeat() >= 0 && hud.localSeat() == hud.activeTurnSeat();
    }

    public static void setHoverTarget(String title, String sub, @Nullable Vec3 worldPos, boolean interactable) {
        hoveredTitle = title == null ? "" : title;
        hoveredSub = sub == null ? "" : sub;
        hoveredWorldPos = worldPos;
        hoveringInteractable = interactable;
    }

    public static String getHoveredTitle() {
        return hoveredTitle;
    }

    public static String getHoveredSub() {
        return hoveredSub;
    }

    @Nullable
    public static Vec3 getHoveredWorldPos() {
        return hoveredWorldPos;
    }

    public static boolean isHoveringInteractable() {
        return hoveringInteractable;
    }

    public static void setLocalAimingSelf(boolean aimingSelf) {
        localAimingSelf = aimingSelf;
    }

    public static boolean isLocalAimingSelf() {
        return localAimingSelf;
    }

    /**
     * Triggers Buckshot Roulette's signature hit sequence:
     * 1 tick blinding crimson-white muzzle flash -> instant smash-cut to pitch black ->
     * muffled heartbeat -> defibrillator paddle shock & violent forward gasp wakeup!
     */
    public static void triggerDefibBlackout() {
        blackoutSequenceTicks = 42;
        fovImpulse = 18.0f;
        wakeupLurch = 0.0f;
        triggerColorFlash(0xFFD8C0, 0.95f);
    }

    public static void triggerFovKick(float deltaDeg) {
        fovImpulse = Math.max(fovImpulse, deltaDeg);
    }

    public static void triggerColorFlash(int rgb, float alpha) {
        flashColor = rgb & 0x00FFFFFF;
        flashAlpha = Math.max(flashAlpha, alpha);
    }

    public static int getBlackoutSequenceTicks() {
        return blackoutSequenceTicks;
    }

    public static float getBlackoutAlpha() {
        if (blackoutSequenceTicks <= 0) {
            return 0.0f;
        }
        // Ticks 41..11: 100% solid pitch black smash-cut!
        if (blackoutSequenceTicks >= 11 && blackoutSequenceTicks <= 41) {
            return 1.0f;
        }
        // Ticks 10..1: fast snap fade out right as defibrillator shocks player awake
        if (blackoutSequenceTicks < 11) {
            return blackoutSequenceTicks / 11.0f;
        }
        return 0.65f;
    }

    public static boolean isDefibChargingTextVisible() {
        return blackoutSequenceTicks >= 13 && blackoutSequenceTicks <= 36;
    }

    public static float getWakeupLurch() {
        return wakeupLurch;
    }

    public static int getFlashColor() {
        return flashColor;
    }

    public static float getFlashAlpha() {
        return flashAlpha;
    }

    public static float getFovImpulse() {
        return fovImpulse;
    }

    public static void triggerGlitch(float amount) {
        chromaticGlitch = Math.min(1.5f, Math.max(chromaticGlitch, amount));
        crtStaticBurst = Math.min(1.2f, Math.max(crtStaticBurst, amount * 0.75f));
    }

    public static void triggerCrimsonPulse(float amount) {
        crimsonPulse = Math.min(1.4f, Math.max(crimsonPulse, amount));
    }

    public static float getChromaticGlitch() {
        return chromaticGlitch;
    }

    public static float getCrimsonPulse() {
        return crimsonPulse;
    }

    public static float getCrtStaticBurst() {
        return crtStaticBurst;
    }

    public static String getCrtFullText() {
        return crtFullText;
    }

    public static String getCrtVisibleText() {
        if (crtFullText.isEmpty()) {
            return "";
        }
        long elapsed = Math.max(0L, System.currentTimeMillis() - crtRevealStartMs);
        int count = (int) Math.min(crtFullText.length(), 1L + elapsed / 26L);
        return crtFullText.substring(0, count);
    }

    public static boolean isCrtTyping() {
        if (crtFullText.isEmpty()) {
            return false;
        }
        long elapsed = Math.max(0L, System.currentTimeMillis() - crtRevealStartMs);
        return (1L + elapsed / 26L) < crtFullText.length();
    }

    public static void tickEffects() {
        Minecraft mc = Minecraft.getInstance();
        // Subtle retro CRT typewriter tick while characters reveal
        if (!crtFullText.isEmpty() && mc.player != null && mc.level != null && isSeatedInMatch()) {
            int curChars = getCrtVisibleText().length();
            if (curChars > crtLastTypedChars) {
                if (curChars - crtLastTypedChars >= 2 || curChars == crtFullText.length()) {
                    mc.level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                            SoundEvents.COMPARATOR_CLICK, SoundSource.MASTER, 0.14f, 1.75f + (curChars % 4) * 0.08f, false);
                }
                crtLastTypedChars = curChars;
            }
        }
        if (blackoutSequenceTicks > 0) {
            blackoutSequenceTicks--;
            if (mc.player != null && mc.level != null) {
                if (blackoutSequenceTicks == 32 || blackoutSequenceTicks == 21) {
                    // Low muffled heartbeat thump in pitch darkness
                    mc.level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                            SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.0f, 0.78f, false);
                } else if (blackoutSequenceTicks == 11) {
                    // Defibrillator paddles slam chest & shock player violently forward!
                    mc.level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                            SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9f, 1.9f, false);
                    mc.level.playLocalSound(mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                            SoundEvents.PLAYER_BREATH, SoundSource.PLAYERS, 0.85f, 0.9f, false);
                    triggerColorFlash(0x9CF4FF, 0.88f);
                    triggerGlitch(1.2f);
                    ClientCameraController.addShake(1.65f);
                    fovImpulse = 18.0f;
                    wakeupLurch = 1.0f;
                }
            }
        }
        if (wakeupLurch > 0.005f) {
            wakeupLurch *= 0.82f;
        } else {
            wakeupLurch = 0.0f;
        }
        if (flashAlpha > 0.0f) {
            flashAlpha = Math.max(0.0f, flashAlpha - 0.055f);
        }
        if (fovImpulse > 0.01f) {
            fovImpulse *= 0.80f;
        } else {
            fovImpulse = 0.0f;
        }
        if (chromaticGlitch > 0.01f) {
            chromaticGlitch *= 0.84f;
        } else {
            chromaticGlitch = 0.0f;
        }
        if (crimsonPulse > 0.01f) {
            crimsonPulse *= 0.88f;
        } else {
            crimsonPulse = 0.0f;
        }
        if (crtStaticBurst > 0.01f) {
            crtStaticBurst *= 0.78f;
        } else {
            crtStaticBurst = 0.0f;
        }
    }
}
