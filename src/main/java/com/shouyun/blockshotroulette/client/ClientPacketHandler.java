package com.shouyun.blockshotroulette.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;

import com.shouyun.blockshotroulette.network.IntroCutscenePayload;
import com.shouyun.blockshotroulette.network.OpenPreMatchChoicePayload;
import com.shouyun.blockshotroulette.network.OpenWaiverScreenPayload;
import com.shouyun.blockshotroulette.network.ScreenEffectPayload;
import com.shouyun.blockshotroulette.network.TableHudSyncPayload;

/**
 * Isolated client-only handler invoked from ModNetworking S2C callbacks.
 */
public final class ClientPacketHandler {
    private static OpenPreMatchChoicePayload queuedPreMatchChoice = null;

    private ClientPacketHandler() {}

    public static void flushQueuedScreens() {
        if (queuedPreMatchChoice == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (ClientCameraController.isReplayPlayback(mc)) {
            queuedPreMatchChoice = null;
            return;
        }
        if (mc.player != null && mc.level != null && mc.screen == null) {
            OpenPreMatchChoicePayload payload = queuedPreMatchChoice;
            queuedPreMatchChoice = null;
            mc.setScreen(new PreMatchStimulantScreen(
                    payload.tablePos(), payload.doorPos(), payload.bossName(), payload.bossMaxHp()));
        }
    }

    public static void handleIntroCutscene(IntroCutscenePayload payload) {
        if (ClientCameraController.isReplayPlayback(Minecraft.getInstance())) {
            return;
        }
        ClientCameraController.startKickDoorCutscene(payload);
    }

    public static void handleOpenWaiver(OpenWaiverScreenPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (ClientCameraController.isReplayPlayback(mc)) {
            return;
        }
        ClientCameraController.focusOnWaiver(true);
        mc.setScreen(new WaiverSignScreen(payload.tablePos(), payload.waiverEntityId(), payload.defaultName()));
    }

    public static void handleOpenPreMatchChoice(OpenPreMatchChoicePayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (ClientCameraController.isReplayPlayback(mc)) {
            queuedPreMatchChoice = null;
            return;
        }
        if (mc.screen instanceof ReceivingLevelScreen || mc.level == null) {
            queuedPreMatchChoice = payload;
            return;
        }
        queuedPreMatchChoice = null;
        mc.setScreen(new PreMatchStimulantScreen(
                payload.tablePos(), payload.doorPos(), payload.bossName(), payload.bossMaxHp()));
    }

    public static void handleHudSync(TableHudSyncPayload payload) {
        if (ClientCameraController.isReplayPlayback(Minecraft.getInstance())) {
            ClientGameState.clearMatchState();
            return;
        }
        ClientGameState.updateHud(payload);
    }

    public static void handleScreenEffect(ScreenEffectPayload payload) {
        if (ClientCameraController.isReplayPlayback(Minecraft.getInstance())) {
            return;
        }
        switch (payload.effectType()) {
            case ScreenEffectPayload.EFFECT_RECOIL -> {
                ClientCameraController.addShake(payload.intensity() * 1.65f);
                ClientCameraController.triggerShotRecoil(payload.intensity() * 1.25f);
                ClientGameState.triggerFovKick(payload.intensity() * 13.5f);
                ClientGameState.triggerColorFlash(0xFFC058, 0.58f);
                ClientGameState.triggerGlitch(payload.intensity() * 0.95f);
                ClientGameState.triggerCrimsonPulse(payload.intensity() * 0.85f);
            }
            case ScreenEffectPayload.EFFECT_BLACKOUT -> {
                ClientCameraController.addShake(2.15f);
                ClientCameraController.triggerShotRecoil(1.6f);
                ClientGameState.triggerGlitch(1.4f);
                ClientGameState.triggerCrimsonPulse(1.2f);
                ClientGameState.triggerDefibBlackout();
            }
            case ScreenEffectPayload.EFFECT_BLANK_CLICK -> {
                ClientCameraController.addShake(0.32f);
                ClientCameraController.triggerBlankFlinch();
                ClientGameState.triggerFovKick(2.8f);
                ClientGameState.triggerColorFlash(0xB8E6FF, 0.16f);
            }
            case ScreenEffectPayload.EFFECT_SPYGLASS_LIVE -> {
                ClientCameraController.addShake(0.45f);
                ClientGameState.triggerFovKick(-5.0f);
                ClientGameState.triggerColorFlash(0xE02020, 0.48f);
                ClientGameState.triggerCrimsonPulse(0.85f);
            }
            case ScreenEffectPayload.EFFECT_SPYGLASS_BLANK -> {
                ClientCameraController.addShake(0.25f);
                ClientGameState.triggerFovKick(-4.0f);
                ClientGameState.triggerColorFlash(0x28A0FF, 0.42f);
            }
            case ScreenEffectPayload.EFFECT_TOTEM_SAVE -> {
                ClientCameraController.addShake(1.10f);
                ClientGameState.triggerFovKick(10.0f);
                ClientGameState.triggerColorFlash(0xFFD740, 0.72f);
                ClientGameState.triggerGlitch(0.8f);
            }
            case ScreenEffectPayload.EFFECT_BOSS_ROAR -> {
                ClientCameraController.addShake(1.45f);
                ClientGameState.triggerFovKick(8.5f);
                ClientGameState.triggerColorFlash(0x9C27B0, 0.52f);
                ClientGameState.triggerGlitch(1.1f);
            }
            case ScreenEffectPayload.EFFECT_STIMULANT -> {
                ClientCameraController.addShake(1.25f);
                ClientGameState.triggerFovKick(16.0f);
                ClientGameState.triggerColorFlash(0xFF2E38, 0.65f);
                ClientGameState.triggerCrimsonPulse(1.35f);
                ClientGameState.triggerGlitch(1.25f);
            }
            case ScreenEffectPayload.EFFECT_ITEM_IMPACT -> {
                ClientCameraController.addShake(payload.intensity() * 0.75f);
                ClientGameState.triggerFovKick(payload.intensity() * 5.0f);
                ClientGameState.triggerGlitch(payload.intensity() * 0.55f);
            }
            case ScreenEffectPayload.EFFECT_MATCH_VICTORY -> {
                ClientCameraController.addShake(0.95f);
                ClientGameState.triggerFovKick(11.0f);
                ClientGameState.triggerColorFlash(0x52FF9A, 0.55f);
                ClientGameState.triggerGlitch(0.75f);
            }
            case ScreenEffectPayload.EFFECT_MATCH_DEFEAT -> {
                ClientCameraController.addShake(1.90f);
                ClientCameraController.triggerShotRecoil(1.4f);
                ClientGameState.triggerFovKick(15.0f);
                ClientGameState.triggerColorFlash(0xCC1018, 0.80f);
                ClientGameState.triggerCrimsonPulse(1.4f);
                ClientGameState.triggerGlitch(1.45f);
            }
            default -> {}
        }
    }
}
