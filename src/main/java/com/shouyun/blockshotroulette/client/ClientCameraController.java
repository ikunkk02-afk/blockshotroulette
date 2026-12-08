package com.shouyun.blockshotroulette.client;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

import com.shouyun.blockshotroulette.entity.ShotgunEntity;
import com.shouyun.blockshotroulette.entity.ShotgunShellEntity;
import com.shouyun.blockshotroulette.entity.TablePropEntity;
import com.shouyun.blockshotroulette.entity.WaiverEntity;
import com.shouyun.blockshotroulette.game.GamePhase;
import com.shouyun.blockshotroulette.game.RouletteItemType;
import com.shouyun.blockshotroulette.network.IntroCutscenePayload;
import com.shouyun.blockshotroulette.network.TableHudSyncPayload;

/**
 * Authentic Buckshot Roulette 6-DOF Cinematic Camera Director:
 * 1. Heavy boot kick-door breach & industrial corridor stride into the spotlighted table
 * 2. Intimate 3D Waiver Signing POV -> tilts up as the Dealer snatches the stamped contract into darkness
 * 3. Two-beat Shell Loading cinematography: Dutch-angle SE tray close-up -> whip-pan to 12-gauge receiver pump rack
 * 4. Grounded human eye-level tabletop free-look (stare across into Dealer's skull or glance down at props)
 * 5. Over-the-barrel confrontational sightline vs suffocating under-the-chin self-aim tremor
 * 6. Ballistic recoil snap, opponent dread push-in, and defibrillator electric wakeup forward gasp
 */
public final class ClientCameraController {
    private static boolean introActive = false;
    private static int introElapsed = 0;
    private static int introDuration = 64;
    private static Vec3 introStart = Vec3.ZERO;
    private static Vec3 introDoorWay = Vec3.ZERO;
    private static Vec3 introSeatPos = Vec3.ZERO;

    private static boolean waiverFocus = false;
    private static float shakeTrauma = 0.0f;
    private static float recoilKick = 0.0f;
    private static float blankFlinch = 0.0f;

    // Smoothly interpolated live camera state (frame-rate independent)
    private static boolean directorActive = false;
    private static Vec3 curPos = Vec3.ZERO;
    private static float curYaw = 180.0f;
    private static float curPitch = 22.0f;
    private static float curRoll = 0.0f;
    private static float curFov = 54.0f;
    private static long lastFrameNanos = 0L;

    // Tension ramp while opponent aims the shotgun straight at our face
    private static float dreadRamp = 0.0f;

    // Optional soft-integration cache for ReplayMod / ReforgedPlayMod playback detection
    private static boolean replayModChecked = false;
    @Nullable
    private static Field replayModInstanceField = null;
    @Nullable
    private static Method replayModGetHandlerMethod = null;

    private ClientCameraController() {}

    /**
     * Returns true while viewing or rendering a replay in ReplayMod / ReforgedPlayMod (or similar replay camera mods).
     * Note: returns false during live gameplay even while recording a replay!
     */
    public static boolean isReplayPlayback(@Nullable Minecraft mc) {
        if (mc == null) {
            return false;
        }
        if (isReplayCameraEntity(mc.player) || isReplayCameraEntity(mc.getCameraEntity())) {
            return true;
        }
        return isReplayModHandlerActive();
    }

    private static boolean isReplayCameraEntity(@Nullable Entity entity) {
        if (entity == null) {
            return false;
        }
        String className = entity.getClass().getName();
        return className.equals("com.replaymod.replay.camera.CameraEntity")
                || className.startsWith("com.replaymod.")
                || className.contains("ReplayCamera");
    }

    private static boolean isReplayModHandlerActive() {
        if (!replayModChecked) {
            replayModChecked = true;
            try {
                Class<?> replayModClass = Class.forName("com.replaymod.replay.ReplayModReplay");
                replayModInstanceField = replayModClass.getField("instance");
                replayModGetHandlerMethod = replayModClass.getMethod("getReplayHandler");
            } catch (Throwable ignored) {
                replayModInstanceField = null;
                replayModGetHandlerMethod = null;
            }
        }
        if (replayModInstanceField == null || replayModGetHandlerMethod == null) {
            return false;
        }
        try {
            Object instance = replayModInstanceField.get(null);
            return instance != null && replayModGetHandlerMethod.invoke(instance) != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * Returns true only when our 1st-person 6-DOF tabletop camera director should actively override the camera.
     * Yields immediately to ReplayMod playback, external camera entities (Freecam / spectator), and F5 third-person!
     */
    public static boolean shouldControlCamera(@Nullable Minecraft mc, @Nullable Camera camera) {
        if (mc == null || mc.player == null || mc.level == null) {
            return false;
        }
        if (!isCinematicViewActive() || isReplayPlayback(mc)) {
            return false;
        }
        Entity camEntity = mc.getCameraEntity();
        if (camEntity != null && camEntity != mc.player) {
            return false;
        }
        if (mc.options.getCameraType() != CameraType.FIRST_PERSON) {
            return false;
        }
        if (camera != null && camera.isDetached()) {
            return false;
        }
        return true;
    }

    public static void startKickDoorCutscene(IntroCutscenePayload payload) {
        if (isReplayPlayback(Minecraft.getInstance())) {
            return;
        }
        BlockPos door = payload.doorPos();
        BlockPos table = payload.tablePos();
        introStart = new Vec3(door.getX() + 0.5, door.getY() + 1.88, door.getZ() + 2.5);
        introDoorWay = new Vec3(door.getX() + 0.5, door.getY() + 1.92, door.getZ() - 0.5);
        introSeatPos = new Vec3(table.getX() + 0.5, table.getY() + 2.74, table.getZ() + 2.84);
        introDuration = Math.max(20, payload.durationTicks());
        introElapsed = 0;
        introActive = true;
        directorActive = false;
    }

    public static boolean isIntroActive() {
        return introActive && !isReplayPlayback(Minecraft.getInstance());
    }

    public static boolean isCinematicViewActive() {
        if (isReplayPlayback(Minecraft.getInstance())) {
            return false;
        }
        return introActive || ClientGameState.isSeatedInMatch();
    }

    public static void focusOnWaiver(boolean active) {
        waiverFocus = active;
    }

    public static void addShake(float amount) {
        shakeTrauma = Math.min(2.4f, shakeTrauma + amount);
    }

    public static void triggerShotRecoil(float strength) {
        recoilKick = Math.min(2.4f, recoilKick + strength);
    }

    public static void triggerBlankFlinch() {
        blankFlinch = 1.0f;
    }

    public static float getDreadRamp() {
        return dreadRamp;
    }

    public static double getCurrentRenderedFov() {
        return Mth.clamp(curFov + ClientGameState.getFovImpulse(), 30.0f, 115.0f);
    }

    public static void onClientTick(ClientTickEvent.Pre event) {
        ClientGameState.tickEffects();
        if (shakeTrauma > 0.0f) {
            shakeTrauma = Math.max(0.0f, shakeTrauma - 0.082f);
        }
        if (recoilKick > 0.005f) {
            recoilKick *= 0.70f;
        } else {
            recoilKick = 0.0f;
        }
        if (blankFlinch > 0.005f) {
            blankFlinch *= 0.65f;
        } else {
            blankFlinch = 0.0f;
        }

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || isReplayPlayback(mc)) {
            introActive = false;
            waiverFocus = false;
            directorActive = false;
            dreadRamp = 0.0f;
            if (isReplayPlayback(mc)) {
                ClientGameState.clearMatchState();
            }
            return;
        }

        if (introActive) {
            introElapsed++;
            if (introElapsed == 4) {
                addShake(1.95f);
                ClientGameState.triggerFovKick(13.5f);
                ClientGameState.triggerGlitch(0.85f);
            }
            if (introElapsed >= introDuration) {
                introActive = false;
            }
            return;
        }

        TableHudSyncPayload hud = ClientGameState.getHud();
        if (hud == null || hud.localSeat() < 0) {
            directorActive = false;
            dreadRamp = 0.0f;
            return;
        }

        // Clamp seated look cone only in 1st-person tabletop POV (never lock F5 third-person or external cameras!)
        if (shouldControlCamera(mc, null)) {
            float baseYaw = hud.localSeat() == 0 ? 180.0f : 0.0f;
            float relYaw = Mth.wrapDegrees(player.getYRot() - baseYaw);
            float clampedYaw = baseYaw + Mth.clamp(relYaw, -58.0f, 58.0f);
            float clampedPitch = Mth.clamp(player.getXRot(), -28.0f, 68.0f);
            player.setYRot(clampedYaw);
            player.setXRot(clampedPitch);
        }

        // Build dread ramp while opponent holds shotgun aimed at us
        GamePhase phase = GamePhase.byOrdinal(hud.phaseOrdinal());
        boolean opponentTurn = hud.localSeat() != hud.activeTurnSeat();
        if (opponentTurn && phase == GamePhase.HOLDING_GUN) {
            dreadRamp = Math.min(1.0f, dreadRamp + 0.042f);
        } else {
            dreadRamp = Math.max(0.0f, dreadRamp - 0.14f);
        }
    }

    public static void onRenderHand(RenderHandEvent event) {
        if (shouldControlCamera(Minecraft.getInstance(), null)) {
            event.setCanceled(true);
        }
    }

    public static void onComputeFov(ViewportEvent.ComputeFov event) {
        Minecraft mc = Minecraft.getInstance();
        if (!shouldControlCamera(mc, event.getCamera())) {
            return;
        }
        // CRITICAL: In NeoForge 1.21.1, Camera.setup() calls setPosition(entityEye) AFTER ComputeCameraAngles!
        // ComputeFov runs immediately AFTER Camera.setup() and BEFORE LevelRenderer.renderLevel(),
        // so applying our 6-DOF curPos here actually moves the rendered camera!
        if (introActive || directorActive) {
            event.getCamera().setPosition(curPos);
        }

        // Full compatibility with Magnifier / Zoom mods (WI Zoom, Just Zoom, Zoomify, OK Zoomer, Zume, Spyglass):
        // Registered at EventPriority.HIGH so post-event zoom mods scale our wide-angle FOV naturally,
        // AND if a Mixin or HIGHEST-priority zoom mod already reduced event.getFOV(), preserve its exact zoom ratio!
        double baseVanillaFov = Math.max(30.0, mc.options.fov().get());
        double incomingFov = event.getFOV();
        double renderedFov = getCurrentRenderedFov();
        if (incomingFov < baseVanillaFov * 0.96 || (mc.player != null && mc.player.isScoping())) {
            double zoomRatio = Mth.clamp(incomingFov / baseVanillaFov, 0.04, 1.0);
            renderedFov = Mth.clamp(renderedFov * zoomRatio, 4.0, 120.0);
        }
        event.setFOV(renderedFov);
    }

    public static void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (!shouldControlCamera(mc, event.getCamera())) {
            directorActive = false;
            return;
        }

        long now = System.nanoTime();
        float dt = lastFrameNanos == 0L ? 0.016f : Mth.clamp((now - lastFrameNanos) / 1_000_000_000.0f, 0.001f, 0.05f);
        lastFrameNanos = now;
        double sec = now * 1.0e-9;

        // 1. Kick-door cinematic breach & corridor stride (heavy windup -> violent boot smash -> stride)
        if (introActive) {
            float progress = Mth.clamp((introElapsed + (float) event.getPartialTick()) / introDuration, 0.0f, 1.0f);
            Vec3 pos;
            if (progress < 0.24f) {
                float t = progress / 0.24f;
                float kickCurve = t < 0.30f ? -0.34f * (t / 0.30f) : Mth.lerp((t - 0.30f) / 0.70f, -0.34f, 0.48f);
                pos = introStart.lerp(introDoorWay, Mth.clamp(kickCurve, -0.38f, 1.0f));
            } else {
                float t = smoothstep((progress - 0.24f) / 0.76f);
                Vec3 mid = introStart.lerp(introDoorWay, 0.48);
                pos = t < 0.44f ? mid.lerp(introDoorWay, t / 0.44f) : introDoorWay.lerp(introSeatPos, (t - 0.44f) / 0.56f);
            }
            float stepBob = progress > 0.24f ? Mth.sin(progress * Mth.PI * 7.5f) * 2.1f : 0.0f;
            float kickRoll = introElapsed < 14 ? Mth.sin(introElapsed * 0.62f) * 9.0f : Mth.sin(progress * Mth.PI * 3.8f) * 1.4f;

            curPos = pos.add(0.0, Math.abs(stepBob) * 0.03, 0.0);
            curYaw = 180.0f;
            curPitch = Mth.lerp(progress, 0.0f, 16.0f) + stepBob;
            curRoll = kickRoll;
            curFov = Mth.lerp(progress, 76.0f, 78.0f);

            applyCamera(event, curPos, curYaw, curPitch, curRoll);
            return;
        }

        // 2. Seated Buckshot Roulette 6-DOF Director
        TableHudSyncPayload hud = ClientGameState.getHud();
        if (hud == null || hud.localSeat() < 0) {
            directorActive = false;
            return;
        }

        BlockPos tablePos = hud.tablePos();
        Vec3 tableCenter = new Vec3(tablePos.getX() + 0.5, tablePos.getY(), tablePos.getZ() + 0.5);
        int localSeat = hud.localSeat();
        double seatSign = (localSeat == 0) ? 1.0 : -1.0;
        float baseYaw = (localSeat == 0) ? 180.0f : 0.0f;
        GamePhase phase = GamePhase.byOrdinal(hud.phaseOrdinal());
        boolean myTurn = (localSeat == hud.activeTurnSeat());

        // Inspect live world entities around the table for beat-exact framing
        AABB scan = new AABB(tablePos).inflate(4.5);
        ShotgunEntity gun = null;
        List<ShotgunEntity> guns = mc.level.getEntitiesOfClass(ShotgunEntity.class, scan);
        if (!guns.isEmpty()) {
            gun = guns.get(0);
        }
        WaiverEntity waiver = null;
        List<WaiverEntity> waivers = mc.level.getEntitiesOfClass(WaiverEntity.class, scan);
        if (!waivers.isEmpty()) {
            waiver = waivers.get(0);
        }
        boolean previewShellsOnTray = false;
        for (ShotgunShellEntity sh : mc.level.getEntitiesOfClass(ShotgunShellEntity.class, scan)) {
            if (!sh.isEjected() && sh.isAlive()) {
                previewShellsOnTray = true;
                break;
            }
        }
        TablePropEntity activeProp = null;
        for (TablePropEntity prop : mc.level.getEntitiesOfClass(TablePropEntity.class, scan)) {
            if (prop.isUsing()) {
                activeProp = prop;
                break;
            }
        }

        Vec3 targetPos;
        float targetYaw;
        float targetPitch;
        float targetRoll = 0.0f;
        float targetFov;
        float lerpSpeed = 8.0f;

        float playerYaw = player.getYRot();
        float playerPitch = player.getXRot();
        float relPlayerYaw = Mth.wrapDegrees(playerYaw - baseYaw);

        if (waiverFocus || phase == GamePhase.WAIVER_SIGNING) {
            boolean slidingToBoss = waiver != null && waiver.getWaiverState() == WaiverEntity.STATE_SLIDE_TO_BOSS;
            if (slidingToBoss) {
                // Watch the Dealer snatch the stamped blood-sealed contract across the table into darkness!
                targetPos = tableCenter.add(0.0, 2.58, 2.48 * seatSign);
                float[] aim = lookAngles(targetPos, tableCenter.add(0.0, 1.05, -0.35 * seatSign));
                targetYaw = aim[0];
                targetPitch = aim[1];
                targetFov = 64.0f;
                lerpSpeed = 6.5f;
            } else {
                // Directly over the 3D Waiver Signing Machine (top green LCD -> paper & signature pad -> 3D keys)
                targetPos = tableCenter.add(0.0, 2.28, 1.56 * seatSign);
                float[] aim = lookAngles(targetPos, tableCenter.add(0.0, 0.98, 0.68 * seatSign));
                targetYaw = aim[0];
                targetPitch = aim[1];
                targetFov = 62.0f;
                lerpSpeed = 9.5f;
            }
        } else if (phase == GamePhase.SHOW_SHELLS) {
            if (previewShellsOnTray) {
                // Beat 1: Wide dramatic Dutch-angle over the expanded 8-shell East center tray!
                Vec3 trayTarget = tableCenter.add(1.31, 1.07, 0.0);
                targetPos = tableCenter.add(1.38, 2.52, 2.18 * seatSign);
                float[] aim = lookAngles(targetPos, trayTarget);
                targetYaw = aim[0];
                targetPitch = aim[1];
                targetRoll = -2.8f;
                targetFov = 60.0f;
                lerpSpeed = 8.5f;
            } else {
                // Beat 2: Aggressive whip-pan to side-profile view of the 12-gauge receiver racking!
                targetPos = tableCenter.add(-0.56 * seatSign, 2.24, 2.08 * seatSign);
                float[] aim = lookAngles(targetPos, tableCenter.add(0.0, 1.12, 0.0));
                targetYaw = aim[0];
                targetPitch = aim[1];
                targetRoll = -2.4f;
                targetFov = 58.0f;
                lerpSpeed = 12.5f;
            }
        } else if (phase == GamePhase.DEAL_ITEMS) {
            // Expansive wide-angle pullback framing the entire 68x58px 8-slot table & both supply hatches!
            targetPos = tableCenter.add(0.0, 2.90, 2.96 * seatSign);
            targetYaw = baseYaw + relPlayerYaw * 0.15f;
            targetPitch = 36.0f;
            targetFov = 82.0f;
            lerpSpeed = 7.5f;
        } else if (phase == GamePhase.ANIMATING_ITEM && activeProp != null) {
            RouletteItemType itemType = activeProp.getItemType();
            int itemTicks = activeProp.getUseTicks();
            if (myTurn && itemType == RouletteItemType.SPYGLASS) {
                // Dramatic breech zoom watching the spyglass & chamber shell reveal cleanly
                targetPos = tableCenter.add(0.0, 2.18, 1.72 * seatSign);
                float[] aim = lookAngles(targetPos, tableCenter.add(0.0, 1.14, 0.04 * seatSign));
                targetYaw = aim[0];
                targetPitch = aim[1];
                targetRoll = -1.8f;
                targetFov = 48.0f;
                lerpSpeed = 11.0f;
            } else if (myTurn && itemType == RouletteItemType.HANDSAW) {
                // Aggressive Dutch-angle framing the saw chewing through the shotgun barrel
                float sawVib = (itemTicks >= 8 && itemTicks <= 28) ? (float) Math.sin(sec * 36.0) * 0.85f : 0.0f;
                targetPos = tableCenter.add(0.82 * seatSign, 2.12, 1.78 * seatSign);
                float[] aim = lookAngles(targetPos, tableCenter.add(0.10, 1.10, 0.0));
                targetYaw = aim[0] + sawVib * 0.4f;
                targetPitch = aim[1] + sawVib * 0.35f;
                targetRoll = -5.0f + sawVib;
                targetFov = 52.0f;
                lerpSpeed = 11.5f;
            } else if (myTurn && itemType == RouletteItemType.MILK_BUCKET) {
                if (itemTicks < 18) {
                    // Beat 1: Foreground chug POV with breathing room
                    targetPos = tableCenter.add(0.0, 2.48, 2.48 * seatSign);
                    float[] aim = lookAngles(targetPos, activeProp.position().add(0.0, 0.06, 0.0));
                    targetYaw = aim[0];
                    targetPitch = aim[1];
                    targetRoll = 2.2f;
                    targetFov = 60.0f;
                    lerpSpeed = 10.0f;
                } else {
                    // Beat 2: Punchy whip-pan to the 12-gauge ejection port as the shell flies out!
                    targetPos = tableCenter.add(0.72 * seatSign, 2.18, 1.88 * seatSign);
                    float[] aim = lookAngles(targetPos, tableCenter.add(0.0, 1.12, 0.0));
                    targetYaw = aim[0];
                    targetPitch = aim[1];
                    targetRoll = -3.0f;
                    targetFov = 54.0f;
                    lerpSpeed = 13.0f;
                }
            } else if (myTurn && itemType == RouletteItemType.CHAINS) {
                if (itemTicks < 12) {
                    targetPos = tableCenter.add(0.0, 2.62, 2.52 * seatSign);
                    float[] aim = lookAngles(targetPos, activeProp.position().add(0.0, 0.10, 0.0));
                    targetYaw = aim[0];
                    targetPitch = aim[1];
                    targetRoll = -1.6f;
                    targetFov = 64.0f;
                    lerpSpeed = 9.5f;
                } else {
                    targetPos = tableCenter.add(0.32 * seatSign, 2.42, 2.04 * seatSign);
                    float[] aim = lookAngles(targetPos, tableCenter.add(0.0, 1.24, -1.05 * seatSign));
                    targetYaw = aim[0];
                    targetPitch = aim[1];
                    targetRoll = 3.2f;
                    targetFov = 58.0f;
                    lerpSpeed = 12.0f;
                }
            } else if (myTurn && itemType == RouletteItemType.GOLDEN_APPLE) {
                targetPos = tableCenter.add(0.0, 2.48, 2.52 * seatSign);
                float[] aim = lookAngles(targetPos, activeProp.position().add(0.0, 0.04, 0.0));
                targetYaw = aim[0];
                targetPitch = aim[1];
                targetRoll = -1.4f;
                targetFov = 60.0f;
                lerpSpeed = 9.5f;
            } else if (myTurn && itemType == RouletteItemType.INVERTER) {
                targetPos = tableCenter.add(-0.28 * seatSign, 2.34, 2.32 * seatSign);
                float[] aim = lookAngles(targetPos, activeProp.position().add(0.0, 0.05, 0.0));
                targetYaw = aim[0];
                targetPitch = aim[1];
                targetRoll = -2.4f;
                targetFov = 56.0f;
                lerpSpeed = 10.5f;
            } else if (myTurn && itemType == RouletteItemType.ENDER_PEARL) {
                targetPos = tableCenter.add(0.0, 2.54, 2.34 * seatSign);
                float[] aim = lookAngles(targetPos, tableCenter.add(0.0, 1.56, -0.10 * seatSign));
                targetYaw = aim[0];
                targetPitch = aim[1];
                targetRoll = (float) Math.sin(sec * 5.0) * 2.6f;
                targetFov = 58.0f;
                lerpSpeed = 9.5f;
            } else if (myTurn && itemType == RouletteItemType.MINI_TOTEM) {
                targetPos = tableCenter.add(0.0, 2.26, 2.40 * seatSign);
                float[] aim = lookAngles(targetPos, activeProp.position().add(0.0, 0.10, 0.0));
                targetYaw = aim[0];
                targetPitch = aim[1];
                targetRoll = 1.8f;
                targetFov = 58.0f;
                lerpSpeed = 9.5f;
            } else {
                // Track opponent's item animation across the wide table!
                targetPos = tableCenter.add(0.0, 2.66, 2.58 * seatSign);
                float[] aim = lookAngles(targetPos, activeProp.position().add(0.0, 0.18, 0.0));
                targetYaw = aim[0];
                targetPitch = aim[1];
                targetFov = 64.0f;
                lerpSpeed = 9.5f;
            }
        } else if (myTurn && (phase == GamePhase.HOLDING_GUN || phase == GamePhase.ANIMATING_SHOT || phase == GamePhase.ANIMATING_PUMP)) {
            boolean aimingSelf = (gun != null && gun.getPoseState() == ShotgunEntity.POSE_AIM_SELF)
                    || (phase == GamePhase.HOLDING_GUN && ClientGameState.isLocalAimingSelf());
            if (aimingSelf && phase != GamePhase.ANIMATING_PUMP) {
                // High-tension under-the-chin tremor staring down your own reversed 12-gauge bore!
                float tremor = (float) Math.sin(sec * 18.0) * 0.45f;
                targetPos = tableCenter.add(0.0, 2.46, 2.44 * seatSign);
                targetYaw = baseYaw + relPlayerYaw * 0.10f + tremor * 0.50f;
                targetPitch = 16.0f + tremor;
                targetRoll = 4.0f;
                targetFov = 64.0f;
                lerpSpeed = 11.5f;
            } else if (phase == GamePhase.ANIMATING_PUMP) {
                // Punchy rack-eject camera dip watching the smoking hull spin out!
                targetPos = tableCenter.add(0.12 * seatSign, 2.50, 2.50 * seatSign);
                targetYaw = baseYaw;
                targetPitch = 15.0f;
                targetRoll = -2.2f;
                targetFov = 66.0f;
                lerpSpeed = 10.5f;
            } else {
                // Confrontational over-the-barrel sightline straight across the wide table into the Opponent/Boss!
                targetPos = tableCenter.add(0.0, 2.54, 2.56 * seatSign);
                targetYaw = baseYaw + relPlayerYaw * 0.16f;
                targetPitch = 11.0f;
                targetRoll = -1.2f;
                targetFov = 70.0f;
                lerpSpeed = 11.5f;
            }
        } else if (!myTurn && phase != GamePhase.WAITING && phase != GamePhase.MATCH_OVER) {
            boolean bossAimingAtUs = (phase == GamePhase.HOLDING_GUN || phase == GamePhase.ANIMATING_SHOT)
                    && (gun == null || gun.getPoseState() != ShotgunEntity.POSE_AIM_SELF);
            boolean bossAimingSelf = (phase == GamePhase.HOLDING_GUN || phase == GamePhase.ANIMATING_SHOT)
                    && gun != null && gun.getPoseState() == ShotgunEntity.POSE_AIM_SELF;

            if (bossAimingAtUs) {
                // SIGNATURE BUCKSHOT DREAD PUSH-IN from comfortable wide angle down toward the Boss's barrel!
                double zDist = Mth.lerp(dreadRamp, 2.74, 2.08);
                double yPos = Mth.lerp(dreadRamp, 2.64, 2.34);
                float pulse = (float) Math.sin(sec * 12.5) * dreadRamp;
                targetPos = tableCenter.add(0.0, yPos, zDist * seatSign);
                targetYaw = baseYaw + pulse * 0.65f;
                targetPitch = Mth.lerp(dreadRamp, 10.0f, 12.5f) + pulse * 0.45f;
                targetRoll = Mth.lerp(dreadRamp, 0.0f, -3.0f) + pulse * 2.0f;
                targetFov = Mth.lerp(dreadRamp, 74.0f, 52.0f);
                lerpSpeed = 8.0f;
            } else if (bossAimingSelf) {
                // Tense framing watching the Dealer press the muzzle under its own jaw!
                targetPos = tableCenter.add(0.0, 2.62, 2.54 * seatSign);
                targetYaw = baseYaw;
                targetPitch = 9.0f;
                targetRoll = -2.0f;
                targetFov = 62.0f;
                lerpSpeed = 8.5f;
            } else {
                // Spacious wide-angle view across the entire 8-slot table at the Dealer / Boss
                targetPos = tableCenter.add(0.0, 2.72, 2.80 * seatSign);
                targetYaw = baseYaw + relPlayerYaw * 0.14f;
                targetPitch = 14.0f;
                targetFov = 78.0f;
                lerpSpeed = 7.0f;
            }
        } else {
            // Spacious wide-angle Buckshot tabletop view: all 8 South & 8 North slots, shotgun, tray & Boss clearly visible!
            Vec3 basePos = tableCenter.add(0.0, 2.74, 2.84 * seatSign);
            Vec3 hoverPos = ClientGameState.getHoveredWorldPos();
            if (hoverPos != null && ClientGameState.isHoveringInteractable()) {
                Vec3 dir = hoverPos.subtract(basePos).normalize();
                targetPos = basePos.add(dir.scale(0.24));
                targetFov = 70.0f;
            } else {
                double lean = Mth.clamp((playerPitch - 24.0f) / 42.0f, -0.20f, 1.0f);
                targetPos = basePos.add(0.0, -lean * 0.08, -lean * 0.20 * seatSign);
                targetFov = Mth.lerp((float) Math.max(0.0, lean), 78.0f, 80.0f);
            }
            targetYaw = playerYaw;
            targetPitch = playerPitch;
            lerpSpeed = 13.5f;
        }

        // Apply visceral ballistic recoil kick, dry-fire flinch & defibrillator wakeup forward gasp!
        if (recoilKick > 0.01f) {
            targetPos = targetPos.add(0.0, 0.08 * recoilKick, 0.34 * recoilKick * seatSign);
            targetPitch -= 12.2f * recoilKick;
            targetRoll += 5.8f * recoilKick;
        }
        if (blankFlinch > 0.01f) {
            targetPos = targetPos.add(0.0, -0.04 * blankFlinch, 0.06 * blankFlinch * seatSign);
            targetPitch += 2.6f * blankFlinch;
            targetRoll -= 1.8f * blankFlinch;
        }
        float lurch = ClientGameState.getWakeupLurch();
        if (lurch > 0.01f) {
            targetPos = targetPos.add(0.0, -0.42 * lurch, 0.40 * lurch * seatSign);
            targetPitch += 28.0f * lurch;
            targetRoll -= 13.0f * lurch;
        }

        // Organic horror breathing sway (intensified in Death Duel overdrive!)
        float swayAmp = hud.deathDuel() ? 1.85f : 1.0f;
        float breathPitch = (float) Math.sin(sec * (hud.deathDuel() ? 2.6 : 1.45)) * 0.28f * swayAmp;
        float breathRoll = (float) Math.cos(sec * (hud.deathDuel() ? 1.8 : 0.92)) * 0.22f * swayAmp;

        if (!directorActive) {
            curPos = targetPos;
            curYaw = targetYaw;
            curPitch = targetPitch;
            curRoll = targetRoll;
            curFov = targetFov;
            directorActive = true;
        } else {
            float alpha = 1.0f - (float) Math.exp(-lerpSpeed * dt);
            curPos = curPos.lerp(targetPos, alpha);
            curYaw = curYaw + Mth.wrapDegrees(targetYaw - curYaw) * alpha;
            curPitch = Mth.lerp(alpha, curPitch, targetPitch);
            curRoll = Mth.lerp(alpha, curRoll, targetRoll);
            curFov = Mth.lerp(alpha, curFov, targetFov);
        }

        applyCamera(event, curPos, curYaw, curPitch + breathPitch, curRoll + breathRoll);
    }

    private static void applyCamera(ViewportEvent.ComputeCameraAngles event, Vec3 pos, float yaw, float pitch, float roll) {
        if (shakeTrauma > 0.001f) {
            double time = System.nanoTime() * 0.000000055;
            float mag = shakeTrauma * shakeTrauma * 5.0f;
            yaw += (float) (Math.sin(time * 1.7) * mag);
            pitch += (float) (Math.cos(time * 2.1) * mag);
            roll += (float) (Math.sin(time * 2.9) * mag * 0.95f);
        }

        event.getCamera().setPosition(pos);
        event.setYaw(yaw);
        event.setPitch(pitch);
        event.setRoll(roll);
    }

    private static float[] lookAngles(Vec3 from, Vec3 to) {
        double dx = to.x - from.x;
        double dy = to.y - from.y;
        double dz = to.z - from.z;
        double horiz = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, horiz)));
        return new float[] { yaw, pitch };
    }

    private static float smoothstep(float x) {
        x = Mth.clamp(x, 0.0f, 1.0f);
        return x * x * (3.0f - 2.0f * x);
    }
}
