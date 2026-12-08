package com.shouyun.blockshotroulette.client;

import java.util.List;
import java.util.Optional;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import com.shouyun.blockshotroulette.BlockshotRouletteClient;
import com.shouyun.blockshotroulette.block.DevilDoorBlock;
import com.shouyun.blockshotroulette.entity.ShotgunEntity;
import com.shouyun.blockshotroulette.entity.TablePropEntity;
import com.shouyun.blockshotroulette.game.GamePhase;
import com.shouyun.blockshotroulette.network.QuickChallengePayload;
import com.shouyun.blockshotroulette.network.TableActionPayload;
import com.shouyun.blockshotroulette.network.TableHudSyncPayload;

/**
 * Pure 3D tabletop crosshair interaction aligned directly with the 6-DOF cinematic camera:
 * - Handles F7 quick-challenge near monsters/Bosses
 * - Raycasts from the active Camera position/look vector against 3D TablePropEntity and ShotgunEntity
 * - Drives prop hover animations & camera hover push-in
 * - Drives real-time 3D shotgun aiming (W/look-up = Opponent, S/look-down = Self)
 */
public final class ClientTableController {
    private static TablePropEntity hoveredProp = null;
    private static ShotgunEntity hoveredGun = null;
    private static int gunActionCooldownTicks = 0;

    private ClientTableController() {}

    public static void markGunActionSubmitted() {
        gunActionCooldownTicks = 10;
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (gunActionCooldownTicks > 0) {
            gunActionCooldownTicks--;
        }
        if (player == null || mc.level == null || ClientCameraController.isReplayPlayback(mc)) {
            clearHover();
            return;
        }

        TableHudSyncPayload hud = ClientGameState.getHud();
        if (mc.screen instanceof GunTargetScreen) {
            clearHover();
            boolean stillHolding = hud != null
                    && ClientGameState.isLocalPlayersTurn()
                    && GamePhase.byOrdinal(hud.phaseOrdinal()) == GamePhase.HOLDING_GUN;
            if (!stillHolding) {
                mc.setScreen(null);
            }
            return;
        }

        if (mc.screen != null) {
            clearHover();
            return;
        }
        ClientPacketHandler.flushQueuedScreens();
        if (mc.screen != null) {
            clearHover();
            return;
        }

        // F7: quick-challenge nearby Boss / hostile monster / friend directly into a match
        while (BlockshotRouletteClient.QUICK_CHALLENGE_KEY.consumeClick()) {
            int targetId = mc.crosshairPickEntity != null ? mc.crosshairPickEntity.getId() : -1;
            PacketDistributor.sendToServer(new QuickChallengePayload(targetId));
        }

        if (hud == null) {
            clearHover();
            return;
        }

        BlockPos tablePos = hud.tablePos();
        GamePhase phase = GamePhase.byOrdinal(hud.phaseOrdinal());
        boolean myTurn = ClientGameState.isLocalPlayersTurn();

        // Clear previous prop hover flags around this table
        AABB scan = new AABB(tablePos).inflate(5.5);
        List<TablePropEntity> props = mc.level.getEntitiesOfClass(TablePropEntity.class, scan);
        for (TablePropEntity p : props) {
            p.setClientHovered(false);
        }
        hoveredProp = null;
        hoveredGun = null;

        if (!myTurn) {
            ClientGameState.setHoverTarget("", "", null, false);
            ClientGameState.setLocalAimingSelf(false);
            return;
        }

        if (phase == GamePhase.HOLDING_GUN) {
            ClientGameState.setHoverTarget("", "", null, false);
            // 2-step Buckshot Roulette flow: picking up the shotgun opens the zero-blur target selection overlay
            if (gunActionCooldownTicks == 0) {
                String opponentName = hud.localSeat() == 0 ? hud.seat1Name() : hud.seat0Name();
                mc.setScreen(new GunTargetScreen(tablePos, opponentName, hud.deathDuel()));
            }
            return;
        }

        ClientGameState.setLocalAimingSelf(false);

        if (phase != GamePhase.TURN_IDLE) {
            ClientGameState.setHoverTarget("", "", null, false);
            return;
        }

        // Raycast from the actual 6-DOF cinematic camera (works accurately even while zoomed in with Zoom/Magnifier mods!)
        Camera cam = mc.gameRenderer.getMainCamera();
        Vec3 eye = cam.getPosition();
        Vec3 look = new Vec3(cam.getLookVector());
        Vec3 end = eye.add(look.scale(8.5));

        double bestDist = Double.MAX_VALUE;
        Entity bestEntity = null;

        for (TablePropEntity prop : props) {
            if (prop.isUsing() || prop.getOwnerSeat() != hud.localSeat()) {
                continue;
            }
            AABB box = prop.getBoundingBox().inflate(0.12);
            Optional<Vec3> hit = box.clip(eye, end);
            if (hit.isPresent()) {
                double d = eye.distanceToSqr(hit.get());
                if (d < bestDist) {
                    bestDist = d;
                    bestEntity = prop;
                }
            }
        }

        List<ShotgunEntity> guns = mc.level.getEntitiesOfClass(ShotgunEntity.class, scan);
        for (ShotgunEntity gun : guns) {
            AABB box = gun.getBoundingBox().inflate(0.22);
            Optional<Vec3> hit = box.clip(eye, end);
            if (hit.isPresent()) {
                double d = eye.distanceToSqr(hit.get());
                if (d < bestDist) {
                    bestDist = d;
                    bestEntity = gun;
                }
            }
        }

        if (bestEntity instanceof TablePropEntity prop) {
            hoveredProp = prop;
            prop.setClientHovered(true);
            ClientGameState.setHoverTarget(
                    "[点击] " + prop.getItemType().displayName().getString(),
                    prop.getItemType().description().getString(),
                    prop.position().add(0.0, 0.14, 0.0),
                    true);
        } else if (bestEntity instanceof ShotgunEntity gun) {
            hoveredGun = gun;
            ClientGameState.setHoverTarget(
                    "[左键点击] 抓起 12 号霰弹枪",
                    "拿起后选择瞄准对手或自己开火（防误触）",
                    gun.position().add(0.0, 0.12, 0.0),
                    true);
        } else {
            ClientGameState.setHoverTarget("", "", null, false);
        }
    }

    public static void onInteractionClick(InputEvent.InteractionKeyMappingTriggered event) {
        if (ClientCameraController.isReplayPlayback(Minecraft.getInstance())) {
            return;
        }
        if (!ClientCameraController.isCinematicViewActive()) {
            // Allow right-clicking anywhere on the full 3x3 Devil Door face (including eye-level upper half!)
            if (event.isUseItem() && tryInteractNearbyDevilDoor(event)) {
                event.setSwingHand(true);
                event.setCanceled(true);
            }
            return;
        }

        // Always block vanilla attack/break/place/pick while seated at the table or in the intro cutscene!
        event.setSwingHand(false);
        event.setCanceled(true);

        if (ClientCameraController.isIntroActive()) {
            return;
        }
        TableHudSyncPayload hud = ClientGameState.getHud();
        if (hud == null) {
            return;
        }

        BlockPos tablePos = hud.tablePos();
        GamePhase phase = GamePhase.byOrdinal(hud.phaseOrdinal());

        // Allow right-clicking while seated in WAITING to start the match against the Dealer
        if (phase == GamePhase.WAITING && event.isUseItem()) {
            PacketDistributor.sendToServer(new TableActionPayload(tablePos, TableActionPayload.ACTION_REQUEST_SIT, 0));
            return;
        }

        if (!ClientGameState.isLocalPlayersTurn()) {
            return;
        }

        if (phase == GamePhase.HOLDING_GUN) {
            // Do NOT fire on raw left-click while HOLDING_GUN: GunTargetScreen handles target selection & trigger pull safely!
            if (event.isUseItem()) {
                markGunActionSubmitted();
                PacketDistributor.sendToServer(new TableActionPayload(tablePos, TableActionPayload.ACTION_PUT_DOWN_GUN, 0));
            }
            return;
        }

        if (phase == GamePhase.TURN_IDLE && (event.isAttack() || event.isUseItem())) {
            if (hoveredProp != null) {
                PacketDistributor.sendToServer(new TableActionPayload(
                        tablePos, TableActionPayload.ACTION_USE_ITEM, hoveredProp.getSlotIndex()));
            } else if (hoveredGun != null) {
                PacketDistributor.sendToServer(new TableActionPayload(
                        tablePos, TableActionPayload.ACTION_PICKUP_GUN, 0));
            }
        }
    }

    private static boolean tryInteractNearbyDevilDoor(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.gameMode == null || mc.screen != null) {
            return false;
        }
        // If vanilla crosshair is already directly on a DevilDoorBlock, let normal vanilla use handle it
        if (mc.hitResult instanceof BlockHitResult bhr
                && mc.level.getBlockState(bhr.getBlockPos()).getBlock() instanceof DevilDoorBlock) {
            return false;
        }
        Vec3 eye = player.getEyePosition(1.0f);
        Vec3 look = player.getViewVector(1.0f);
        Vec3 end = eye.add(look.scale(4.5));
        BlockPos playerPos = player.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(playerPos.offset(-4, -3, -4), playerPos.offset(4, 2, 4))) {
            BlockState state = mc.level.getBlockState(pos);
            if (!(state.getBlock() instanceof DevilDoorBlock) || state.getValue(DevilDoorBlock.OPEN)) {
                continue;
            }
            Direction facing = state.getValue(DevilDoorBlock.FACING);
            boolean zAligned = (facing == Direction.NORTH || facing == Direction.SOUTH);
            AABB doorBox = zAligned
                    ? new AABB(pos.getX() - 1.0, pos.getY(), pos.getZ() + 0.35, pos.getX() + 2.0, pos.getY() + 3.0, pos.getZ() + 0.65)
                    : new AABB(pos.getX() + 0.35, pos.getY(), pos.getZ() - 1.0, pos.getX() + 0.65, pos.getY() + 3.0, pos.getZ() + 2.0);
            Optional<Vec3> hit = doorBox.clip(eye, end);
            if (hit.isPresent()) {
                BlockHitResult synthetic = new BlockHitResult(hit.get(), facing.getOpposite(), pos.immutable(), false);
                mc.gameMode.useItemOn(player, event.getHand(), synthetic);
                return true;
            }
        }
        return false;
    }

    private static void clearHover() {
        hoveredProp = null;
        hoveredGun = null;
        ClientGameState.setHoverTarget("", "", null, false);
    }
}
