package com.shouyun.blockshotroulette.block;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import com.shouyun.blockshotroulette.BlockshotRoulette;
import com.shouyun.blockshotroulette.entity.DragonDealerEntity;
import com.shouyun.blockshotroulette.entity.SeatEntity;
import com.shouyun.blockshotroulette.entity.ShotgunEntity;
import com.shouyun.blockshotroulette.entity.ShotgunShellEntity;
import com.shouyun.blockshotroulette.entity.TablePropEntity;
import com.shouyun.blockshotroulette.entity.WaiverEntity;
import com.shouyun.blockshotroulette.game.BossProfile;
import com.shouyun.blockshotroulette.game.GamePhase;
import com.shouyun.blockshotroulette.game.RouletteAI;
import com.shouyun.blockshotroulette.game.RouletteItemType;
import com.shouyun.blockshotroulette.item.StimulantItem;
import com.shouyun.blockshotroulette.network.IntroCutscenePayload;
import com.shouyun.blockshotroulette.network.OpenPreMatchChoicePayload;
import com.shouyun.blockshotroulette.network.OpenWaiverScreenPayload;
import com.shouyun.blockshotroulette.network.ScreenEffectPayload;
import com.shouyun.blockshotroulette.network.TableActionPayload;
import com.shouyun.blockshotroulette.network.TableHudSyncPayload;
import com.shouyun.blockshotroulette.registry.ModBlockEntities;
import com.shouyun.blockshotroulette.registry.ModDimensions;
import com.shouyun.blockshotroulette.registry.ModEntities;
import com.shouyun.blockshotroulette.registry.ModSounds;

/**
 * Authoritative server-side 2-player Blockshot Roulette game engine + GeckoLib animated table.
 *
 * Seat 0 = South (+Z) Challenger
 * Seat 1 = North (-Z) Friend (2P PvP) OR Dealer/Boss AI (1v1 PvE)
 */
public class RouletteTableBlockEntity extends BlockEntity implements GeoBlockEntity {
    public static final int MAX_ITEM_SLOTS = 8;

    // Wide 8-slot table (68x58 px) 2x4 grid offsets (pixels / 16.0), cleanly above Y=15.10 felt:
    // Slots 0..3 = inner row (closer to shotgun), Slots 4..7 = outer row (closer to player)
    public static final double[] SLOT_X_OFFSETS = {
            -21.0 / 16.0, -7.5 / 16.0, 7.5 / 16.0, 21.0 / 16.0,
            -21.0 / 16.0, -7.5 / 16.0, 7.5 / 16.0, 21.0 / 16.0
    };
    public static final double[] SLOT_Z_SOUTH_OFFSETS = {
            11.2 / 16.0, 11.2 / 16.0, 11.2 / 16.0, 11.2 / 16.0,
            20.2 / 16.0, 20.2 / 16.0, 20.2 / 16.0, 20.2 / 16.0
    };
    public static final double[] SLOT_Z_NORTH_OFFSETS = {
            -11.2 / 16.0, -11.2 / 16.0, -11.2 / 16.0, -11.2 / 16.0,
            -20.2 / 16.0, -20.2 / 16.0, -20.2 / 16.0, -20.2 / 16.0
    };
    public static final double SLOT_Y_SURFACE = 15.20 / 16.0;

    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation ANIM_HATCH_OPEN = RawAnimation.begin().thenPlayAndHold("hatch_open");
    private static final RawAnimation ANIM_HATCH_CLOSE = RawAnimation.begin().thenPlayAndHold("hatch_close");
    private static final RawAnimation ANIM_TRAY_PRESENT = RawAnimation.begin().thenPlayAndHold("tray_present");
    private static final RawAnimation ANIM_TRAY_HIDE = RawAnimation.begin().thenPlayAndHold("tray_hide");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Random random = new Random();

    // Synced table animations
    private boolean hatchOpen = false;
    private boolean trayPresent = false;
    private boolean clientSeenHatchOpen = false;
    private boolean clientSeenTrayPresent = false;

    // Room links
    @Nullable
    private BlockPos linkedDoorPos;
    @Nullable
    private BlockPos linkedLampPos;

    // Match state
    private GamePhase phase = GamePhase.WAITING;
    private int phaseTimer = 0;
    private int activeTurnSeat = 0;
    private boolean aiOpponent = true;
    private BossProfile bossProfile = BossProfile.DEALER;

    private final UUID[] seatPlayerUuids = new UUID[2];
    private final UUID[] seatEntityUuids = new UUID[2];
    private final String[] seatNames = new String[] { "CHALLENGER", "DEALER" };
    private final int[] seatHp = new int[] { 6, 6 };
    private int maxHp = 6;
    private final boolean[] seatTotem = new boolean[] { false, false };
    private boolean deathDuel = false;
    private int roundNumber = 0;

    // 2 sides x 8 slots (2x4 Buckshot grid per side)
    private final RouletteItemType[][] itemSlots = new RouletteItemType[2][MAX_ITEM_SLOTS];
    private final UUID[][] propEntityUuids = new UUID[2][MAX_ITEM_SLOTS];

    // Hidden server-only chamber (true = LIVE, false = BLANK)
    private final List<Boolean> chamber = new ArrayList<>();
    private int lastRevealedLive = 0;
    private int lastRevealedBlank = 0;
    private boolean sawedOff = false;
    private int handcuffedSeat = -1;
    private final int[] privatePeek = new int[] { 0, 0 }; // 0=none, 1=live, 2=blank
    private int aiKnownShell = 0;
    private boolean aiPerkCheckedThisTurn = false;

    // Pending action state for animation timing
    private boolean pendingShotTargetSelf = false;
    private boolean pendingShotWasLive = false;
    private int pendingShotShooter = 0;
    private int pendingItemSeat = -1;
    private int pendingItemSlot = -1;
    @Nullable
    private RouletteItemType pendingItemType = null;
    private int pendingItemEffectTick = 0;
    private boolean pendingItemApplied = false;
    private int gunPickupSafetyTicks = 0;
    private int waiverSubStage = 0; // 0=sliding_in, 1=waiting_sign, 2=stamping, 3=sliding_out

    // World entities managed by this table
    @Nullable
    private UUID shotgunUuid;
    @Nullable
    private UUID waiverUuid;
    @Nullable
    private UUID spyglassPreviewShellUuid;
    private final List<UUID> previewShellUuids = new ArrayList<>();
    @Nullable
    private UUID boundBossUuid;
    @Nullable
    private UUID remoteBossUuid;
    @Nullable
    private ResourceKey<Level> bossOriginDimension;
    @Nullable
    private Vec3 bossOriginPos;
    private boolean spawnedDefaultDealer = false;
    private boolean bossOriginallyNoAi = false;
    private boolean bossOriginallyInvulnerable = false;
    private int dealerKnockbackTicks = 0;
    private int dealerEmergenceTicks = 0;
    private int lampFlickerTicks = 0;

    // Intro player waiting to be seated & pre-match return positions
    @Nullable
    private UUID introPlayerUuid;
    private final Map<UUID, Vec3> returnPositions = new HashMap<>();
    private final Map<UUID, ResourceKey<Level>> returnDimensions = new HashMap<>();
    private String statusMessage = "靠近怪物按 F7 直接开局，或右键赌桌入座";
    private int statusMessageSeq = 1;
    private int hudSyncCounter = 0;

    public RouletteTableBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ROULETTE_TABLE.get(), pos, state);
    }

    public void setLinkedRoomAnchors(@Nullable BlockPos doorPos, @Nullable BlockPos lampPos) {
        this.linkedDoorPos = doorPos;
        this.linkedLampPos = lampPos;
        setChanged();
    }

    public boolean isHatchOpen() {
        return hatchOpen;
    }

    public boolean isTrayPresent() {
        return trayPresent;
    }

    public GamePhase getPhase() {
        return phase;
    }

    public boolean isOwnedShotgun(UUID uuid) {
        return this.shotgunUuid != null && this.shotgunUuid.equals(uuid);
    }

    public boolean isOwnedWaiver(UUID uuid) {
        return this.waiverUuid != null && this.waiverUuid.equals(uuid);
    }

    public boolean isOwnedDealer(UUID uuid) {
        return this.boundBossUuid != null && this.boundBossUuid.equals(uuid);
    }

    public boolean isIntroPlayer(UUID uuid) {
        return this.introPlayerUuid != null && this.introPlayerUuid.equals(uuid);
    }

    public void abortMatchOnLogout(ServerPlayer player) {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (this.phase != GamePhase.WAITING || this.boundBossUuid != null || this.remoteBossUuid != null) {
            resetMatchInternal(serverLevel, true);
        }
    }

    public boolean isOwnedProp(UUID uuid) {
        for (int s = 0; s < 2; s++) {
            for (int i = 0; i < MAX_ITEM_SLOTS; i++) {
                if (uuid.equals(propEntityUuids[s][i])) {
                    return true;
                }
            }
        }
        return false;
    }

    public int getSeatOfPlayer(UUID uuid) {
        for (int i = 0; i < 2; i++) {
            if (uuid.equals(seatPlayerUuids[i])) {
                return i;
            }
        }
        return -1;
    }

    private void setStatus(String message) {
        String clean = message == null ? "" : message.replaceAll("§.", "");
        if (!clean.equals(this.statusMessage)) {
            this.statusMessage = clean;
            this.statusMessageSeq++;
        }
    }

    private void checkAndArmDeathDuel(ServerLevel serverLevel, @Nullable ServerPlayer player) {
        if (player != null && StimulantItem.consumeArmed(player)) {
            this.deathDuel = true;
            sendEffectToSeat(serverLevel, 0, ScreenEffectPayload.EFFECT_STIMULANT, 1.0f);
            setStatus("【兴奋剂生效 · 死亡对决】胜者斩杀对手，败者即刻死亡！");
        }
    }

    /**
     * Triggered when a player right-clicks the closed Devil Door:
     * If Stimulant is already armed, breach immediately; otherwise prompt Stimulant vs Normal right outside the door!
     */
    public void onDevilDoorClicked(ServerPlayer player, BlockPos doorPos) {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (this.phase != GamePhase.WAITING && this.phase != GamePhase.MATCH_OVER) {
            setStatus("赌局正在进行中，请稍候...");
            broadcastHud(serverLevel);
            return;
        }
        saveReturnLocationIfAbsent(player);
        this.linkedDoorPos = doorPos;
        if (StimulantItem.isArmed(player)) {
            if (serverLevel.getBlockEntity(doorPos) instanceof DevilDoorBlockEntity doorBe) {
                doorBe.kickOpen(80);
            }
            startKickDoorIntro(player, doorPos);
            return;
        }
        String oppName = this.aiOpponent ? this.seatNames[1] : "恶魔庄家";
        int oppMaxHp = this.bossProfile.getDefaultMaxHp();
        PacketDistributor.sendToPlayer(player, new OpenPreMatchChoicePayload(this.worldPosition, doorPos, oppName, oppMaxHp));
    }

    /**
     * F7 vs Boss / Hostile Mob:
     * Bind opponent to North seat, teleport player outside the closed Devil Door, and prompt Stimulant vs Normal
     * before kicking open the door (or breach immediately if Stimulant was already consumed!).
     */
    public void startOrPromptF7MobSequence(ServerPlayer challenger, BossProfile profile, LivingEntity opponent) {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        resetMatchInternal(serverLevel, false);
        bindBoss(serverLevel, profile, opponent, challenger);
        BlockPos doorPos = this.linkedDoorPos != null ? this.linkedDoorPos : this.worldPosition.offset(0, 0, 6);
        this.linkedDoorPos = doorPos;
        if (this.linkedLampPos == null) {
            this.linkedLampPos = this.worldPosition.above(5);
        }
        challenger.stopRiding();
        challenger.teleportTo(serverLevel, doorPos.getX() + 0.5, doorPos.getY() + 0.1, doorPos.getZ() + 2.5, 180.0f, 4.0f);

        if (StimulantItem.isArmed(challenger)) {
            launchDoorKickAndWaiver(serverLevel, challenger, null);
        } else {
            PacketDistributor.sendToPlayer(challenger, new OpenPreMatchChoicePayload(
                    this.worldPosition, doorPos, this.seatNames[1], profile.getDefaultMaxHp()));
        }
    }

    /**
     * Handles the player's pre-door-kick Stimulant choice from PreMatchStimulantScreen.
     */
    public void handlePreMatchChoice(ServerPlayer player, BlockPos doorPos, boolean useStimulant) {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (this.phase != GamePhase.WAITING && this.phase != GamePhase.MATCH_OVER) {
            return;
        }
        saveReturnLocationIfAbsent(player);
        resetMatchInternal(serverLevel, false);
        this.linkedDoorPos = doorPos;
        if (useStimulant) {
            StimulantItem.consumeArmed(player);
            this.deathDuel = true;
            serverLevel.playSound(null, player.blockPosition(), SoundEvents.BREWING_STAND_BREW, SoundSource.PLAYERS, 0.9f, 0.75f);
            serverLevel.playSound(null, player.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.0f, 0.85f);
            PacketDistributor.sendToPlayer(player, new ScreenEffectPayload(ScreenEffectPayload.EFFECT_STIMULANT, 1.0f));
        }
        launchDoorKickAndWaiver(serverLevel, player, null);
    }

    /**
     * Triggered when a player kicks open the linked Devil Door.
     */
    public void startKickDoorIntro(ServerPlayer player, BlockPos doorPos) {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (this.phase != GamePhase.WAITING && this.phase != GamePhase.MATCH_OVER) {
            setStatus("赌局正在进行中，请稍候...");
            broadcastHud(serverLevel);
            return;
        }
        resetMatchInternal(serverLevel, false);
        this.linkedDoorPos = doorPos;
        if (this.linkedLampPos == null) {
            this.linkedLampPos = this.worldPosition.above(5);
        }
        this.introPlayerUuid = player.getUUID();
        this.seatPlayerUuids[0] = player.getUUID();
        this.seatNames[0] = player.getGameProfile().getName();
        if (this.aiOpponent) {
            this.seatNames[1] = this.bossProfile.displayName().getString();
        }
        this.phase = GamePhase.INTRO_CUTSCENE;
        this.phaseTimer = 64; // ~3.2s kick + walk-in rail
        setStatus("踹开铁门，步入地下赌局...");
        checkAndArmDeathDuel(serverLevel, player);
        setSpotlightLit(serverLevel, false);

        PacketDistributor.sendToPlayer(player, new IntroCutscenePayload(doorPos, this.worldPosition, 0, 64));
        syncBlockAndHud(serverLevel);
    }

    /**
     * F7 full Buckshot Roulette sequence vs a nearby monster/Boss:
     * Bind monster to North seat -> teleport player outside Devil Door -> kick open door -> walk to table -> sign waiver -> start!
     */
    public void startFullF7MobSequence(ServerPlayer challenger, BossProfile profile, LivingEntity opponent) {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        resetMatchInternal(serverLevel, false);
        bindBoss(serverLevel, profile, opponent, challenger);
        launchDoorKickAndWaiver(serverLevel, challenger, null);
    }

    /**
     * F7 full Buckshot Roulette sequence vs a nearby friend (2P PvP):
     * Seat friend at North seat -> challenger kicks open Devil Door -> signs waiver -> 2P match starts!
     */
    public void startFullF7PvpSequence(ServerPlayer challenger, ServerPlayer friend) {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        resetMatchInternal(serverLevel, false);
        this.aiOpponent = false;
        seatPlayer(serverLevel, friend, 1);
        launchDoorKickAndWaiver(serverLevel, challenger, friend);
    }

    private void launchDoorKickAndWaiver(ServerLevel serverLevel, ServerPlayer challenger, @Nullable ServerPlayer seat1Friend) {
        BlockPos doorPos = this.linkedDoorPos != null ? this.linkedDoorPos : this.worldPosition.offset(0, 0, 6);
        if (this.linkedLampPos == null) {
            this.linkedLampPos = this.worldPosition.above(5);
        }

        // Place challenger right outside the Devil Door facing North (-Z)
        challenger.stopRiding();
        challenger.teleportTo(serverLevel, doorPos.getX() + 0.5, doorPos.getY() + 0.1, doorPos.getZ() + 2.5, 180.0f, 4.0f);

        // Kick open the linked Devil Door block entity
        if (serverLevel.getBlockEntity(doorPos) instanceof DevilDoorBlockEntity doorBe) {
            doorBe.kickOpen(80);
        }

        this.introPlayerUuid = challenger.getUUID();
        this.seatPlayerUuids[0] = challenger.getUUID();
        this.seatNames[0] = challenger.getGameProfile().getName();
        if (seat1Friend != null) {
            this.seatPlayerUuids[1] = seat1Friend.getUUID();
            this.seatNames[1] = seat1Friend.getGameProfile().getName();
        }
        this.phase = GamePhase.INTRO_CUTSCENE;
        this.phaseTimer = 64; // Kick-door + corridor stride -> seats player -> slides waiver
        setStatus(this.deathDuel ? "【兴奋剂生效 · 死亡对决】踹开恶魔之门，一命定生死..." : "踹开恶魔之门，进入赌局...");
        checkAndArmDeathDuel(serverLevel, challenger);
        PacketDistributor.sendToPlayer(challenger, new IntroCutscenePayload(doorPos, this.worldPosition, 0, 64));
        syncBlockAndHud(serverLevel);
    }

    /**
     * F7 quick-challenge helper (skipping door/waiver, kept for commands if needed).
     */
    public void startInstantMobMatch(ServerPlayer challenger, BossProfile profile, LivingEntity opponent) {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        resetMatchInternal(serverLevel, false);
        bindBoss(serverLevel, profile, opponent, challenger);
        seatPlayer(serverLevel, challenger, 0);
        setSpotlightLit(serverLevel, true);
        setStatus("已锁定对手 【" + this.seatNames[1] + "】，赌局立刻开始！");
        checkAndArmDeathDuel(serverLevel, challenger);
        beginRoundInit(serverLevel);
    }

    /**
     * F7 quick-challenge against another nearby player: seat both and jump straight into 2P PvP.
     */
    public void startInstantPvpMatch(ServerPlayer challenger, ServerPlayer friend) {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        resetMatchInternal(serverLevel, false);
        this.aiOpponent = false;
        seatPlayer(serverLevel, challenger, 0);
        seatPlayer(serverLevel, friend, 1);
        setSpotlightLit(serverLevel, true);
        setStatus("双人对决开始！祝你好运...");
        checkAndArmDeathDuel(serverLevel, challenger);
        beginRoundInit(serverLevel);
    }

    public void saveReturnLocation(ServerPlayer player) {
        if (!ModDimensions.isRouletteDimension(player.level())) {
            this.returnPositions.put(player.getUUID(), player.position());
            this.returnDimensions.put(player.getUUID(), player.level().dimension());
        }
        BlockshotRoulette.savePlayerReturnLocation(player);
    }

    public void saveReturnLocationIfAbsent(ServerPlayer player) {
        if (!ModDimensions.isRouletteDimension(player.level())) {
            this.returnPositions.putIfAbsent(player.getUUID(), player.position());
            this.returnDimensions.putIfAbsent(player.getUUID(), player.level().dimension());
        }
        BlockshotRoulette.savePlayerReturnLocation(player);
    }

    @Nullable
    public Vec3 getSavedReturnPos(UUID uuid) {
        return this.returnPositions.get(uuid);
    }

    @Nullable
    public ResourceKey<Level> getSavedReturnDimension(UUID uuid) {
        return this.returnDimensions.get(uuid);
    }

    public boolean teleportPlayerBack(ServerPlayer player) {
        Vec3 pos = this.returnPositions.remove(player.getUUID());
        ResourceKey<Level> dim = this.returnDimensions.remove(player.getUUID());
        if (pos == null) {
            return false;
        }
        BlockshotRoulette.clearPlayerReturnLocation(player);
        player.stopRiding();
        ServerLevel targetLevel = (dim != null && player.getServer() != null)
                ? player.getServer().getLevel(dim) : player.serverLevel();
        if (targetLevel == null) {
            targetLevel = player.serverLevel();
        }
        player.teleportTo(targetLevel, pos.x, pos.y + 0.1, pos.z, player.getYRot(), player.getXRot());
        return true;
    }

    public void triggerWaiverCeremony(ServerPlayer player) {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (getSeatOfPlayer(player.getUUID()) == -1) {
            seatPlayer(serverLevel, player, 0);
        }
        beginWaiverPhase(serverLevel);
    }

    /**
     * Direct right-click on the table: sit in Seat 0 or Seat 1 (for 2P PvP), or start vs AI/Boss immediately.
     */
    public void onTableRightClicked(ServerPlayer player) {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (this.phase == GamePhase.MATCH_OVER) {
            resetMatchInternal(serverLevel, false);
        }

        int existingSeat = getSeatOfPlayer(player.getUUID());
        if (this.phase == GamePhase.WAITING) {
            if (existingSeat == -1) {
                if (seatPlayerUuids[0] == null) {
                    saveReturnLocationIfAbsent(player);
                    seatPlayer(serverLevel, player, 0);
                    setStatus("已入座南席！再次右键挑战 " + seatNames[1] + "（可先服用兴奋剂进入死亡对决）");
                    syncBlockAndHud(serverLevel);
                } else if (seatPlayerUuids[1] == null) {
                    // Second human player joins -> 2P PvP starts immediately!
                    saveReturnLocationIfAbsent(player);
                    this.aiOpponent = false;
                    seatPlayer(serverLevel, player, 1);
                    setStatus("双人就绪，生死赌局开启！");
                    checkAndArmDeathDuel(serverLevel, getPlayerByUuid(serverLevel, seatPlayerUuids[0]));
                    beginRoundInit(serverLevel);
                } else {
                    setStatus("两人赌桌已满，请等待本局结束...");
                    broadcastHud(serverLevel);
                }
            } else if (existingSeat == 0 && seatPlayerUuids[1] == null) {
                // Start 1v1 vs Dealer / bound Boss with authentic 3D waiver signing ceremony!
                this.aiOpponent = true;
                this.seatNames[1] = this.bossProfile.displayName().getString();
                checkAndArmDeathDuel(serverLevel, player);
                beginWaiverPhase(serverLevel);
            }
            return;
        }

        if (this.phase == GamePhase.WAIVER_SIGNING && existingSeat == 0 && waiverSubStage == 1) {
            openWaiverForPlayer(serverLevel, player);
        }
    }

    /**
     * Starts a match immediately via command (/roulette start ...).
     */
    public void startCommandMatch(ServerPlayer challenger, boolean pvp, BossProfile profile, boolean skipWaiver) {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        resetMatchInternal(serverLevel, false);
        this.aiOpponent = !pvp;
        this.bossProfile = profile;
        seatPlayer(serverLevel, challenger, 0);
        setSpotlightLit(serverLevel, true);

        if (pvp) {
            this.seatNames[1] = "等待好友";
            setStatus("已开启 2 人联机模式，让好友右键赌桌入座北席即可开局！");
            syncBlockAndHud(serverLevel);
            return;
        }

        this.seatNames[1] = profile.displayName().getString();
        checkAndArmDeathDuel(serverLevel, challenger);
        if (skipWaiver) {
            beginRoundInit(serverLevel);
        } else {
            beginWaiverPhase(serverLevel);
        }
    }

    /**
     * Binds an in-world Boss entity (Ender Dragon, Wither, Warden, or custom Mob) to Seat 1.
     */
    public void bindBoss(ServerLevel serverLevel, BossProfile profile, @Nullable LivingEntity realBoss, ServerPlayer initiator) {
        releaseBoundBoss(serverLevel, false, false, null);
        sweepOrphanedDealers(serverLevel);
        this.bossProfile = profile;
        this.aiOpponent = true;
        this.seatNames[1] = realBoss != null ? realBoss.getDisplayName().getString() : profile.displayName().getString();

        if (realBoss != null && realBoss.isAlive()) {
            this.bossOriginDimension = realBoss.level().dimension();
            this.bossOriginPos = realBoss.position();
            this.bossOriginallyInvulnerable = realBoss.isInvulnerable();
            this.remoteBossUuid = null;

            LivingEntity activeBoss = realBoss;
            boolean isDragon = realBoss instanceof EnderDragon;
            Vec3 anchorPos = new Vec3(
                    this.worldPosition.getX() + 0.5,
                    this.worldPosition.getY() + 0.05,
                    this.worldPosition.getZ() + 0.5 - 2.12);

            if (isDragon) {
                // Keep Ender Dragon safely in its home dimension (EndDragonFight), freeze it, and apply stakes remotely!
                realBoss.setInvulnerable(true);
                if (realBoss instanceof Mob mob) {
                    this.bossOriginallyNoAi = mob.isNoAi();
                    mob.setNoAi(true);
                    mob.setTarget(null);
                }
                this.remoteBossUuid = realBoss.getUUID();
                this.boundBossUuid = null;
            } else if (realBoss.level() != serverLevel) {
                // Transition Boss / Hostile Mob cleanly into the dedicated Roulette Room dimension
                DimensionTransition transition = new DimensionTransition(
                        serverLevel, anchorPos, Vec3.ZERO, 0.0f, 0.0f, DimensionTransition.DO_NOTHING);
                Entity moved = realBoss.changeDimension(transition);
                if (moved instanceof LivingEntity movedLiving && movedLiving.isAlive()) {
                    activeBoss = movedLiving;
                    activeBoss.setInvulnerable(true);
                    if (activeBoss instanceof Mob mob) {
                        this.bossOriginallyNoAi = mob.isNoAi();
                        mob.setNoAi(true);
                        mob.setTarget(null);
                    }
                    activeBoss.setYRot(0.0f);
                    activeBoss.setYHeadRot(0.0f);
                    activeBoss.setYBodyRot(0.0f);
                    this.boundBossUuid = activeBoss.getUUID();
                } else {
                    // Fallback for modded bosses that forbid cross-dimension travel: freeze remotely
                    realBoss.setInvulnerable(true);
                    if (realBoss instanceof Mob mob) {
                        this.bossOriginallyNoAi = mob.isNoAi();
                        mob.setNoAi(true);
                        mob.setTarget(null);
                    }
                    this.remoteBossUuid = realBoss.getUUID();
                    this.boundBossUuid = null;
                }
            } else {
                realBoss.setInvulnerable(true);
                if (realBoss instanceof Mob mob) {
                    this.bossOriginallyNoAi = mob.isNoAi();
                    mob.setNoAi(true);
                    mob.setTarget(null);
                }
                realBoss.teleportTo(anchorPos.x, anchorPos.y, anchorPos.z);
                realBoss.setYRot(0.0f);
                realBoss.setYHeadRot(0.0f);
                realBoss.setYBodyRot(0.0f);
                this.boundBossUuid = realBoss.getUUID();
            }
            setStatus("已绑定对手 【" + this.seatNames[1] + "】！普通胜负扣 1/3 血，服兴奋剂可进死亡对决");
        } else {
            setStatus("已设定对手为 【" + this.seatNames[1] + "】");
        }
        syncBlockAndHud(serverLevel);
    }

    public void onSeatVacated(int seatIndex) {
        if (seatIndex < 0 || seatIndex > 1) {
            return;
        }
        seatEntityUuids[seatIndex] = null;
        if (this.phase == GamePhase.WAITING || this.phase == GamePhase.MATCH_OVER) {
            seatPlayerUuids[seatIndex] = null;
        }
    }

    // ==================== Tick Loop ====================

    public static void serverTick(Level level, BlockPos pos, BlockState state, RouletteTableBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        be.tickServer(serverLevel);
    }

    private void tickServer(ServerLevel serverLevel) {
        // Choreograph Dealer / bound Boss posture, item reach, aiming lean, and live-shot knockback into darkness!
        if (this.aiOpponent && this.phase != GamePhase.WAITING) {
            tickDealerChoreography(serverLevel);
            if (serverLevel.getGameTime() % 8 == 0) {
                spawnBossAuraParticles(serverLevel);
            }
        }
        if (lampFlickerTicks > 0) {
            lampFlickerTicks--;
            boolean flickerLit = (lampFlickerTicks != 9 && lampFlickerTicks != 8 && lampFlickerTicks != 4);
            setSpotlightLit(serverLevel, flickerLit);
        }
        if (gunPickupSafetyTicks > 0) {
            gunPickupSafetyTicks--;
        }

        // Keep periodic HUD sync alive for seated/nearby players
        hudSyncCounter++;
        if (hudSyncCounter >= 10) {
            hudSyncCounter = 0;
            broadcastHud(serverLevel);
        }

        if (phaseTimer > 0) {
            phaseTimer--;
        }

        switch (phase) {
            case INTRO_CUTSCENE -> tickIntroCutscene(serverLevel);
            case WAIVER_SIGNING -> tickWaiverSigning(serverLevel);
            case ROUND_INIT -> {
                if (phaseTimer == 0) {
                    beginShowShells(serverLevel);
                }
            }
            case SHOW_SHELLS -> tickShowShells(serverLevel);
            case DEAL_ITEMS -> {
                if (phaseTimer == 0) {
                    this.hatchOpen = false;
                    syncBlockToClients();
                    enterTurnIdle(serverLevel);
                }
            }
            case TURN_IDLE -> tickTurnIdle(serverLevel);
            case HOLDING_GUN -> tickHoldingGun(serverLevel);
            case ANIMATING_ITEM -> tickAnimatingItem(serverLevel);
            case ANIMATING_SHOT -> {
                if (phaseTimer == 0) {
                    resolveShotAndPump(serverLevel);
                }
            }
            case ANIMATING_PUMP -> {
                if (phaseTimer == 0) {
                    finishPumpAndAdvance(serverLevel);
                }
            }
            case ROUND_END -> {
                if (phaseTimer == 0) {
                    beginShowShells(serverLevel);
                }
            }
            case MATCH_OVER -> {
                if (phaseTimer == 0) {
                    if (ModDimensions.isRouletteDimension(serverLevel)) {
                        for (int i = 0; i < 2; i++) {
                            ServerPlayer p = getPlayerByUuid(serverLevel, seatPlayerUuids[i]);
                            if (p != null && p.isAlive() && ModDimensions.isRouletteDimension(p.level())) {
                                if (!teleportPlayerBack(p)) {
                                    BlockshotRoulette.teleportPlayerToGlobalReturn(p);
                                }
                            }
                        }
                    }
                    resetMatchInternal(serverLevel, false);
                }
            }
            default -> {}
        }
    }

    private void tickIntroCutscene(ServerLevel serverLevel) {
        if (phaseTimer == 34) {
            ensureDealerPresent(serverLevel);
            dealerEmergenceTicks = 28;
        }
        if (phaseTimer == 28) {
            setSpotlightLit(serverLevel, true);
            serverLevel.playSound(null, this.worldPosition.above(4), SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 1.0f, 0.7f);
        }
        if (phaseTimer == 0) {
            ServerPlayer player = getPlayerByUuid(serverLevel, introPlayerUuid);
            introPlayerUuid = null;
            if (player != null) {
                seatPlayer(serverLevel, player, 0);
                beginWaiverPhase(serverLevel);
            } else {
                resetMatchInternal(serverLevel, false);
            }
        }
    }

    private void beginWaiverPhase(ServerLevel serverLevel) {
        // Keep shotgun completely hidden off-table during contract signing just like Buckshot Roulette!
        clearAllShotgunsAroundTable(serverLevel);
        ensureDealerPresent(serverLevel);
        setSpotlightLit(serverLevel, true);
        clearEntityByUuid(serverLevel, waiverUuid);
        waiverUuid = null;

        WaiverEntity waiver = ModEntities.WAIVER.get().create(serverLevel);
        if (waiver != null) {
            waiver.setPos(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.955, this.worldPosition.getZ() + 0.5);
            waiver.setYRot(180.0f);
            waiver.yRotO = 180.0f;
            waiver.setTablePos(this.worldPosition);
            waiver.setWaiverState(WaiverEntity.STATE_SLIDE_TO_PLAYER);
            waiver.setSignerName(seatNames[0]);
            serverLevel.addFreshEntity(waiver);
            this.waiverUuid = waiver.getUUID();
        }
        if (boundBossUuid != null && serverLevel.getEntity(boundBossUuid) instanceof LivingEntity dealer) {
            dealer.swing(InteractionHand.MAIN_HAND, true);
        }
        this.phase = GamePhase.WAIVER_SIGNING;
        this.waiverSubStage = 0;
        this.phaseTimer = 18;
        setStatus(this.deathDuel
                ? "【死亡对决】请签署生死状... 一枪定生死，绝无退路！"
                : "请直接在桌面 3D 契约上打字、手写签名并按印立契...");
        syncBlockAndHud(serverLevel);
    }

    private void tickWaiverSigning(ServerLevel serverLevel) {
        WaiverEntity waiver = getWaiver(serverLevel);
        if (waiverSubStage == 0 && phaseTimer == 0) {
            waiverSubStage = 1;
            if (waiver != null) {
                waiver.setWaiverState(WaiverEntity.STATE_SIGNING_IDLE);
            }
            ServerPlayer challenger = getPlayerByUuid(serverLevel, seatPlayerUuids[0]);
            if (challenger != null) {
                openWaiverForPlayer(serverLevel, challenger);
            } else {
                beginRoundInit(serverLevel);
            }
        } else if (waiverSubStage == 2 && phaseTimer == 0) {
            waiverSubStage = 3;
            phaseTimer = 16;
            if (waiver != null) {
                waiver.setWaiverState(WaiverEntity.STATE_SLIDE_TO_BOSS);
            }
            if (boundBossUuid != null && serverLevel.getEntity(boundBossUuid) instanceof LivingEntity dealer) {
                dealer.swing(InteractionHand.OFF_HAND, true);
            }
        } else if (waiverSubStage == 3 && phaseTimer == 0) {
            clearEntityByUuid(serverLevel, waiverUuid);
            waiverUuid = null;
            beginRoundInit(serverLevel);
        }
    }

    private void openWaiverForPlayer(ServerLevel serverLevel, ServerPlayer player) {
        WaiverEntity waiver = getWaiver(serverLevel);
        int entityId = waiver != null ? waiver.getId() : -1;
        PacketDistributor.sendToPlayer(player, new OpenWaiverScreenPayload(this.worldPosition, entityId, seatNames[0]));
    }

    public void handleWaiverSubmit(ServerPlayer player, String signerName, String signatureHex) {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (this.phase != GamePhase.WAIVER_SIGNING || getSeatOfPlayer(player.getUUID()) != 0 || waiverSubStage != 1) {
            return;
        }
        String cleaned = signerName == null || signerName.isBlank() ? player.getGameProfile().getName() : signerName.trim();
        if (cleaned.length() > 16) {
            cleaned = cleaned.substring(0, 16);
        }
        this.seatNames[0] = cleaned;
        WaiverEntity waiver = getWaiver(serverLevel);
        if (waiver != null) {
            waiver.setSignerName(cleaned);
            waiver.setSignatureHex(signatureHex);
            waiver.setWaiverState(WaiverEntity.STATE_STAMP_CONFIRM);
        }
        this.waiverSubStage = 2;
        this.phaseTimer = 15;
        setStatus(cleaned + " 已按印立契！庄家正在收走生死状...");
        syncBlockAndHud(serverLevel);
    }

    private void beginRoundInit(ServerLevel serverLevel) {
        ensureDealerPresent(serverLevel);
        checkAndArmDeathDuel(serverLevel, getPlayerByUuid(serverLevel, seatPlayerUuids[0]));
        this.maxHp = this.aiOpponent ? this.bossProfile.getDefaultMaxHp() : 6;
        this.seatHp[0] = this.maxHp;
        this.seatHp[1] = this.maxHp;
        this.seatTotem[0] = false;
        this.seatTotem[1] = false;
        this.handcuffedSeat = -1;
        this.sawedOff = false;
        this.activeTurnSeat = 0;
        this.roundNumber = 0;
        clearAllItems(serverLevel);

        ShotgunEntity gun = ensureShotgunSpawned(serverLevel);
        if (gun != null) {
            gun.setSawedOff(false);
            gun.setHolderSeat(-1);
            gun.setPoseState(ShotgunEntity.POSE_IDLE_TABLE);
            gun.setTargetYaw(-90.0f);
        }

        this.phase = GamePhase.ROUND_INIT;
        this.phaseTimer = 14;
        setStatus(this.deathDuel
                ? "【死亡对决开启】" + this.maxHp + " 格满压电荷！胜者秒杀，败者毙命..."
                : "庄家抬出 12 号霰弹枪，满压 " + this.maxHp + " 格电荷对决开始...");
        syncBlockAndHud(serverLevel);
    }

    private void beginShowShells(ServerLevel serverLevel) {
        clearPreviewShells(serverLevel);
        chamber.clear();
        privatePeek[0] = 0;
        privatePeek[1] = 0;
        aiKnownShell = 0;

        // High-pressure heavy magazine load: 6..8 shells with heavy live-round threat!
        int totalShells = 6 + random.nextInt(3); // 6, 7, or 8 shells
        int liveCount = Math.max(2, Math.min(totalShells - 2, (totalShells / 2) + random.nextInt(2)));
        int blankCount = totalShells - liveCount;
        this.lastRevealedLive = liveCount;
        this.lastRevealedBlank = blankCount;

        for (int i = 0; i < liveCount; i++) {
            chamber.add(true);
        }
        for (int i = 0; i < blankCount; i++) {
            chamber.add(false);
        }

        // Present ordered preview shells flush on the expanded 8-shell East center wing tray
        this.trayPresent = true;
        double trayBaseX = this.worldPosition.getX() + 0.5 + 0.98;
        double trayBaseY = this.worldPosition.getY() + 1.065;
        double trayBaseZ = this.worldPosition.getZ() + 0.5 - 0.12;
        for (int i = 0; i < chamber.size(); i++) {
            ShotgunShellEntity shell = ModEntities.SHOTGUN_SHELL.get().create(serverLevel);
            if (shell != null) {
                int col = i % 4;
                int row = i / 4;
                shell.setPos(trayBaseX + col * 0.22, trayBaseY, trayBaseZ + row * 0.24);
                shell.setYRot(180.0f);
                shell.yRotO = 180.0f;
                shell.configure(chamber.get(i) ? ShotgunShellEntity.KIND_LIVE : ShotgunShellEntity.KIND_BLANK, false, 70);
                serverLevel.addFreshEntity(shell);
                previewShellUuids.add(shell.getUUID());
            }
        }

        // Now shuffle the real server chamber order!
        Collections.shuffle(chamber, random);

        this.phase = GamePhase.SHOW_SHELLS;
        this.phaseTimer = 76; // 54 ticks tray reveal -> 22 ticks dramatic shell load & pump rack!
        setStatus("装填展示：" + liveCount + " 发实弹（红） / " + blankCount + " 发空包弹（蓝） · 共 " + totalShells + " 发");
        syncBlockAndHud(serverLevel);
    }

    private void tickShowShells(ServerLevel serverLevel) {
        if (phaseTimer == 22) {
            // Beat 2 of SHOW_SHELLS: Retract tray, Dealer loads shells & racks the 12-gauge pump!
            clearPreviewShells(serverLevel);
            this.trayPresent = false;
            ShotgunEntity gun = ensureShotgunSpawned(serverLevel);
            if (gun != null) {
                gun.setTargetYaw(-90.0f);
                gun.triggerAction(ShotgunEntity.ACTION_RELOAD_ONE);
            }
            if (boundBossUuid != null && serverLevel.getEntity(boundBossUuid) instanceof LivingEntity dealer) {
                dealer.swing(InteractionHand.MAIN_HAND, true);
            }
            setStatus("全部 " + chamber.size() + " 发霰弹已乱序压入弹仓，拉栓上膛...");
            syncBlockAndHud(serverLevel);
        } else if (phaseTimer == 11) {
            ShotgunEntity gun = ensureShotgunSpawned(serverLevel);
            if (gun != null) {
                gun.triggerAction(ShotgunEntity.ACTION_PUMP_EJECT);
            }
        } else if (phaseTimer == 0) {
            finishShowShellsAndDeal(serverLevel);
        }
    }

    private void finishShowShellsAndDeal(ServerLevel serverLevel) {
        clearPreviewShells(serverLevel);
        this.trayPresent = false;

        // Progressive Buckshot Roulette item escalation:
        // Round 1: 2..4 items -> Round 2: 3..5 -> Round 3: 4..6 -> Round 4+: 5..8 (capped at 8 slots per side!)
        this.roundNumber++;
        int dealCount = switch (this.roundNumber) {
            case 1 -> 2 + random.nextInt(3); // 2..4
            case 2 -> 3 + random.nextInt(3); // 3..5
            case 3 -> 4 + random.nextInt(3); // 4..6
            default -> 5 + random.nextInt(4); // 5..8
        };

        this.hatchOpen = true;
        dealItemsForSeat(serverLevel, 0, dealCount);
        dealItemsForSeat(serverLevel, 1, dealCount);

        this.phase = GamePhase.DEAL_ITEMS;
        this.phaseTimer = 26;
        setStatus("第 " + this.roundNumber + " 轮补给：道具盒弹开，本轮发放 " + dealCount + " 件道具（上限 " + MAX_ITEM_SLOTS + " 格）...");
        syncBlockAndHud(serverLevel);
    }

    private void dealItemsForSeat(ServerLevel serverLevel, int seat, int count) {
        RouletteItemType[] pool = RouletteItemType.values();
        int dealt = 0;
        for (int slot = 0; slot < MAX_ITEM_SLOTS && dealt < count; slot++) {
            if (itemSlots[seat][slot] == null) {
                RouletteItemType chosen = pool[random.nextInt(pool.length)];
                setSlotItem(serverLevel, seat, slot, chosen);
                dealt++;
            }
        }
    }

    private void setSlotItem(ServerLevel serverLevel, int seat, int slot, @Nullable RouletteItemType type) {
        if (slot < 0 || slot >= MAX_ITEM_SLOTS) {
            return;
        }
        clearEntityByUuid(serverLevel, propEntityUuids[seat][slot]);
        propEntityUuids[seat][slot] = null;
        itemSlots[seat][slot] = type;
        if (type == null) {
            return;
        }
        TablePropEntity prop = ModEntities.TABLE_PROP.get().create(serverLevel);
        if (prop != null) {
            double x = this.worldPosition.getX() + 0.5 + SLOT_X_OFFSETS[slot];
            double y = this.worldPosition.getY() + SLOT_Y_SURFACE;
            double z = this.worldPosition.getZ() + 0.5 + (seat == 0 ? SLOT_Z_SOUTH_OFFSETS[slot] : SLOT_Z_NORTH_OFFSETS[slot]);
            prop.setPos(x, y, z);
            prop.configure(this.worldPosition, type, seat, slot);
            serverLevel.addFreshEntity(prop);
            propEntityUuids[seat][slot] = prop.getUUID();
        }
    }

    private void enterTurnIdle(ServerLevel serverLevel) {
        ShotgunEntity gun = ensureShotgunSpawned(serverLevel);
        if (gun != null) {
            gun.setHolderSeat(-1);
            gun.setPoseState(ShotgunEntity.POSE_IDLE_TABLE);
            gun.setTargetYaw(-90.0f);
        }
        this.phase = GamePhase.TURN_IDLE;
        this.aiPerkCheckedThisTurn = false;
        this.phaseTimer = isAiTurn() ? 26 : 0;
        setStatus(isAiTurn()
                ? "轮到 " + seatNames[activeTurnSeat] + " 行动，正在评估桌局..."
                : "轮到你行动：准星点击道具使用，或点击桌面霰弹枪举枪！");
        syncBlockAndHud(serverLevel);
    }

    private boolean isAiTurn() {
        return this.aiOpponent && this.activeTurnSeat == 1;
    }

    private void tickTurnIdle(ServerLevel serverLevel) {
        if (!isAiTurn() || phaseTimer > 0) {
            return;
        }
        // Trigger Boss perks once at start of AI turn
        if (!aiPerkCheckedThisTurn) {
            aiPerkCheckedThisTurn = true;
            if (tryTriggerBossPerk(serverLevel)) {
                phaseTimer = 22;
                return;
            }
        }

        int remLive = countRemaining(true);
        int remBlank = countRemaining(false);
        RouletteAI.Decision decision = RouletteAI.decide(
                this.bossProfile,
                this.itemSlots[1],
                this.itemSlots[0],
                this.seatHp[1],
                this.maxHp,
                remLive,
                remBlank,
                this.sawedOff,
                this.handcuffedSeat == 0,
                this.seatTotem[1],
                this.aiKnownShell,
                this.random
        );

        if (decision.action() == RouletteAI.Decision.Action.USE_ITEM && decision.slotIndex() >= 0) {
            beginUseItem(serverLevel, 1, decision.slotIndex());
        } else {
            // Pick up gun and aim dramatically before pulling trigger!
            ShotgunEntity gun = ensureShotgunSpawned(serverLevel);
            if (gun != null) {
                gun.setHolderSeat(1);
                gun.setTargetYaw(0.0f); // North seat faces South (+Z)
                gun.setPoseState(decision.action() == RouletteAI.Decision.Action.SHOOT_SELF
                        ? ShotgunEntity.POSE_AIM_SELF : ShotgunEntity.POSE_AIM_TARGET);
            }
            if (boundBossUuid != null && serverLevel.getEntity(boundBossUuid) instanceof LivingEntity dealer) {
                dealer.swing(InteractionHand.MAIN_HAND, true);
            }
            this.pendingShotTargetSelf = (decision.action() == RouletteAI.Decision.Action.SHOOT_SELF);
            this.phase = GamePhase.HOLDING_GUN;
            this.phaseTimer = 36; // 1.8s slow Buckshot dread push-in before trigger pull!
            setStatus(seatNames[1] + (pendingShotTargetSelf ? " 将枪口调转抵住自己下颚..." : " 探身举起霰弹枪直指你的眉心！"));
            syncBlockAndHud(serverLevel);
        }
    }

    private void tickHoldingGun(ServerLevel serverLevel) {
        if (isAiTurn() && phaseTimer == 0) {
            executeShot(serverLevel, 1, this.pendingShotTargetSelf);
        }
    }

    private boolean tryTriggerBossPerk(ServerLevel serverLevel) {
        if (bossProfile == BossProfile.ENDER_DRAGON && seatHp[1] <= maxHp / 2 && random.nextFloat() < bossProfile.getPerkChance()) {
            // Ender Dragon scorches 1 random item from challenger
            List<Integer> filled = new ArrayList<>();
            for (int i = 0; i < MAX_ITEM_SLOTS; i++) {
                if (itemSlots[0][i] != null) {
                    filled.add(i);
                }
            }
            if (!filled.isEmpty()) {
                int targetSlot = filled.get(random.nextInt(filled.size()));
                RouletteItemType burned = itemSlots[0][targetSlot];
                setSlotItem(serverLevel, 0, targetSlot, null);
                serverLevel.playSound(null, this.worldPosition, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 1.0f, 1.0f);
                serverLevel.sendParticles(ParticleTypes.DRAGON_BREATH,
                        this.worldPosition.getX() + 0.5 + SLOT_X_OFFSETS[targetSlot],
                        this.worldPosition.getY() + 1.1,
                        this.worldPosition.getZ() + 0.5 + SLOT_Z_SOUTH_OFFSETS[targetSlot],
                        20, 0.15, 0.15, 0.15, 0.02);
                sendEffectToSeat(serverLevel, 0, ScreenEffectPayload.EFFECT_BOSS_ROAR, 0.6f);
                notifyParticipants(serverLevel, Component.literal("§5[末影龙吐息] §d龙息烧毁了你的 " + burned.displayName().getString() + "！"));
                return true;
            }
        } else if (bossProfile == BossProfile.WARDEN && aiKnownShell == 0 && !chamber.isEmpty()
                && random.nextFloat() < bossProfile.getPerkChance()) {
            aiKnownShell = chamber.get(0) ? 1 : 2;
            serverLevel.playSound(null, this.worldPosition, SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 1.0f, 0.9f);
            notifyParticipants(serverLevel, Component.literal("§3[监守者·听音辨弹] §b它侧耳倾听了枪膛的回响..."));
            return true;
        }
        return false;
    }

    // ==================== C2S Player Tabletop Interaction ====================

    public void handleTableAction(ServerPlayer player, TableActionPayload payload) {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        int seat = getSeatOfPlayer(player.getUUID());
        if (payload.actionType() == TableActionPayload.ACTION_REQUEST_SIT) {
            onTableRightClicked(player);
            return;
        }
        if (payload.actionType() == TableActionPayload.ACTION_START_AI) {
            BossProfile profile = BossProfile.values()[Math.max(0, Math.min(BossProfile.values().length - 1, payload.param()))];
            startCommandMatch(player, false, profile, false);
            return;
        }

        if (seat < 0 || seat != activeTurnSeat || isAiTurn()) {
            return;
        }

        ShotgunEntity gun = ensureShotgunSpawned(serverLevel);
        switch (payload.actionType()) {
            case TableActionPayload.ACTION_PICKUP_GUN -> {
                if (this.phase == GamePhase.TURN_IDLE && gun != null) {
                    this.phase = GamePhase.HOLDING_GUN;
                    this.gunPickupSafetyTicks = 6;
                    gun.setHolderSeat(seat);
                    gun.setTargetYaw(seat == 0 ? 180.0f : 0.0f);
                    gun.setPoseState(ShotgunEntity.POSE_AIM_TARGET);
                    serverLevel.playSound(null, this.worldPosition, ModSounds.GUN_PICKUP.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
                    setStatus("已举起 12 号霰弹枪：请选择瞄准【对手】或【自己】开火（右键/Q/ESC 放回）");
                    syncBlockAndHud(serverLevel);
                }
            }
            case TableActionPayload.ACTION_AIM_TARGET -> {
                if (this.phase == GamePhase.HOLDING_GUN && gun != null) {
                    gun.setPoseState(ShotgunEntity.POSE_AIM_TARGET);
                }
            }
            case TableActionPayload.ACTION_AIM_SELF -> {
                if (this.phase == GamePhase.HOLDING_GUN && gun != null) {
                    gun.setPoseState(ShotgunEntity.POSE_AIM_SELF);
                }
            }
            case TableActionPayload.ACTION_PUT_DOWN_GUN -> {
                if (this.phase == GamePhase.HOLDING_GUN && gun != null) {
                    this.gunPickupSafetyTicks = 0;
                    gun.setHolderSeat(-1);
                    gun.setTargetYaw(-90.0f);
                    gun.setPoseState(ShotgunEntity.POSE_PUT_DOWN);
                    this.phase = GamePhase.TURN_IDLE;
                    setStatus("你放下了霰弹枪。继续选择道具或重新举枪...");
                    syncBlockAndHud(serverLevel);
                }
            }
            case TableActionPayload.ACTION_FIRE_TARGET -> {
                if (this.phase == GamePhase.HOLDING_GUN && this.gunPickupSafetyTicks <= 0) {
                    executeShot(serverLevel, seat, false);
                }
            }
            case TableActionPayload.ACTION_FIRE_SELF -> {
                if (this.phase == GamePhase.HOLDING_GUN && this.gunPickupSafetyTicks <= 0) {
                    executeShot(serverLevel, seat, true);
                }
            }
            case TableActionPayload.ACTION_USE_ITEM -> {
                if (this.phase == GamePhase.TURN_IDLE) {
                    int slot = payload.param();
                    if (slot >= 0 && slot < MAX_ITEM_SLOTS && itemSlots[seat][slot] != null) {
                        beginUseItem(serverLevel, seat, slot);
                    }
                }
            }
            default -> {}
        }
    }

    // ==================== Item Execution (All 8 Items) ====================

    private void beginUseItem(ServerLevel serverLevel, int seat, int slot) {
        RouletteItemType type = itemSlots[seat][slot];
        if (type == null) {
            return;
        }
        // Validate pre-conditions
        if (type == RouletteItemType.HANDSAW && this.sawedOff) {
            notifySeat(serverLevel, seat, Component.literal("§e枪管已经被锯短了！"));
            return;
        }
        if (type == RouletteItemType.CHAINS && this.handcuffedSeat == (1 - seat)) {
            notifySeat(serverLevel, seat, Component.literal("§e对手已经被锁链束缚了！"));
            return;
        }
        if (type == RouletteItemType.GOLDEN_APPLE && this.seatHp[seat] >= this.maxHp) {
            notifySeat(serverLevel, seat, Component.literal("§e当前生命值已满！"));
            return;
        }
        if (type == RouletteItemType.MINI_TOTEM && this.seatTotem[seat]) {
            notifySeat(serverLevel, seat, Component.literal("§e本回合已激活图腾护盾！"));
            return;
        }

        // Play prop's 3D use animation
        UUID propUuid = propEntityUuids[seat][slot];
        Entity e = propUuid != null ? serverLevel.getEntity(propUuid) : null;
        if (e instanceof TablePropEntity prop) {
            prop.triggerUseAnimation(type.getUseDurationTicks());
        }
        if (seat == 1 && boundBossUuid != null && serverLevel.getEntity(boundBossUuid) instanceof LivingEntity dealer) {
            dealer.swing(InteractionHand.MAIN_HAND, true);
        }
        itemSlots[seat][slot] = null;
        propEntityUuids[seat][slot] = null;

        this.pendingItemSeat = seat;
        this.pendingItemSlot = slot;
        this.pendingItemType = type;
        this.pendingItemApplied = false;
        this.pendingItemEffectTick = Math.max(1, type.getUseDurationTicks() - type.getEffectTriggerTick());
        this.phase = GamePhase.ANIMATING_ITEM;
        this.phaseTimer = type.getUseDurationTicks();
        setStatus(seatNames[seat] + " 发动道具 【" + type.displayName().getString() + "】...");
        syncBlockAndHud(serverLevel);
    }

    private void tickAnimatingItem(ServerLevel serverLevel) {
        if (pendingItemType != null) {
            int elapsed = pendingItemType.getUseDurationTicks() - phaseTimer;
            runItemChoreographyBeat(serverLevel, pendingItemSeat, pendingItemType, elapsed);
            if (!pendingItemApplied && phaseTimer == pendingItemEffectTick) {
                pendingItemApplied = true;
                applyItemEffect(serverLevel, pendingItemSeat, pendingItemType);
            }
        }
        if (phaseTimer == 0) {
            clearEntityByUuid(serverLevel, spyglassPreviewShellUuid);
            spyglassPreviewShellUuid = null;
            pendingItemType = null;
            pendingItemApplied = false;
            if (chamber.isEmpty()) {
                this.phase = GamePhase.ROUND_END;
                this.phaseTimer = 24;
                setStatus("弹匣已空，正在准备下一轮装弹...");
                syncBlockAndHud(serverLevel);
            } else {
                enterTurnIdle(serverLevel);
            }
        }
    }

    private void runItemChoreographyBeat(ServerLevel serverLevel, int seat, RouletteItemType type, int elapsed) {
        double cx = this.worldPosition.getX() + 0.5;
        double ty = this.worldPosition.getY();
        double cz = this.worldPosition.getZ() + 0.5;
        double seatSign = seat == 0 ? 1.0 : -1.0;

        switch (type) {
            case HANDSAW -> {
                if (elapsed == 4) {
                    serverLevel.playSound(null, this.worldPosition, SoundEvents.IRON_DOOR_CLOSE, SoundSource.PLAYERS, 0.7f, 1.35f);
                } else if (elapsed == 10 || elapsed == 17) {
                    serverLevel.playSound(null, this.worldPosition, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.95f, elapsed == 10 ? 0.95f : 1.15f);
                    serverLevel.sendParticles(ParticleTypes.CRIT, cx + 0.14, ty + 1.12, cz, 14, 0.16, 0.08, 0.08, 0.12);
                    serverLevel.sendParticles(ParticleTypes.FLAME, cx + 0.14, ty + 1.10, cz, 8, 0.12, 0.05, 0.06, 0.04);
                    serverLevel.sendParticles(ParticleTypes.SMOKE, cx + 0.14, ty + 1.14, cz, 6, 0.10, 0.06, 0.06, 0.02);
                    sendEffectToAllParticipants(serverLevel, ScreenEffectPayload.EFFECT_ITEM_IMPACT, 0.45f);
                }
            }
            case MILK_BUCKET -> {
                if (elapsed == 8 || elapsed == 14) {
                    serverLevel.playSound(null, this.worldPosition, SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 0.95f, elapsed == 8 ? 0.95f : 1.08f);
                    serverLevel.sendParticles(ParticleTypes.CLOUD, cx, ty + 1.78, cz + 1.18 * seatSign, 5, 0.10, 0.08, 0.10, 0.01);
                }
            }
            case SPYGLASS -> {
                if (elapsed == 8) {
                    serverLevel.playSound(null, this.worldPosition, SoundEvents.SPYGLASS_USE, SoundSource.PLAYERS, 1.0f, 1.0f);
                    sendEffectToSeat(serverLevel, seat, ScreenEffectPayload.EFFECT_ITEM_IMPACT, 0.25f);
                }
            }
            case CHAINS -> {
                if (elapsed == 8) {
                    serverLevel.playSound(null, this.worldPosition, SoundEvents.CHAIN_STEP, SoundSource.PLAYERS, 1.0f, 0.85f);
                } else if (elapsed == 14) {
                    serverLevel.playSound(null, this.worldPosition, SoundEvents.CHAIN_FALL, SoundSource.PLAYERS, 1.0f, 0.75f);
                }
            }
            case GOLDEN_APPLE -> {
                if (elapsed == 8 || elapsed == 12) {
                    serverLevel.playSound(null, this.worldPosition, SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 0.95f, elapsed == 8 ? 0.95f : 1.10f);
                    serverLevel.sendParticles(ParticleTypes.END_ROD, cx, ty + 1.82, cz + 1.24 * seatSign, 5, 0.12, 0.10, 0.12, 0.02);
                }
            }
            case INVERTER -> {
                if (elapsed == 10) {
                    serverLevel.playSound(null, this.worldPosition, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.95f, 1.35f);
                    serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK, cx, ty + 1.64, cz + 1.08 * seatSign, 8, 0.10, 0.08, 0.10, 0.06);
                }
            }
            case ENDER_PEARL -> {
                if (elapsed == 6 || elapsed == 12 || elapsed == 16) {
                    if (elapsed == 6) {
                        serverLevel.playSound(null, this.worldPosition, SoundEvents.ENDERMAN_STARE, SoundSource.PLAYERS, 0.35f, 1.35f);
                    }
                    serverLevel.sendParticles(ParticleTypes.PORTAL, cx, ty + 1.62, cz, 14, 0.22, 0.18, 0.22, 0.10);
                    serverLevel.sendParticles(ParticleTypes.REVERSE_PORTAL, cx, ty + 1.62, cz, 8, 0.16, 0.12, 0.16, 0.04);
                }
            }
            case MINI_TOTEM -> {
                if (elapsed == 10) {
                    serverLevel.playSound(null, this.worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.45f, 1.45f);
                    serverLevel.sendParticles(ParticleTypes.END_ROD, cx, ty + 1.68, cz + 0.92 * seatSign, 10, 0.16, 0.16, 0.16, 0.04);
                }
            }
        }
    }

    private void applyItemEffect(ServerLevel serverLevel, int seat, RouletteItemType type) {
        int opponent = 1 - seat;
        switch (type) {
            case SPYGLASS -> {
                if (!chamber.isEmpty()) {
                    boolean live = chamber.get(0);
                    if (seat == 1 && aiOpponent) {
                        aiKnownShell = live ? 1 : 2;
                        notifyParticipants(serverLevel, Component.literal("§e" + seatNames[seat] + " 用望远镜窥探了当前枪膛..."));
                    } else {
                        privatePeek[seat] = live ? 1 : 2;
                        sendEffectToSeat(serverLevel, seat,
                                live ? ScreenEffectPayload.EFFECT_SPYGLASS_LIVE : ScreenEffectPayload.EFFECT_SPYGLASS_BLANK, 1.0f);
                        // In 1v1 PvE, also reveal the 3D shell briefly right above the shotgun breech like Buckshot Roulette!
                        if (this.aiOpponent) {
                            clearEntityByUuid(serverLevel, spyglassPreviewShellUuid);
                            ShotgunShellEntity preview = ModEntities.SHOTGUN_SHELL.get().create(serverLevel);
                            if (preview != null) {
                                preview.setPos(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.24, this.worldPosition.getZ() + 0.5);
                                preview.setYRot(180.0f);
                                preview.yRotO = 180.0f;
                                preview.configure(live ? ShotgunShellEntity.KIND_LIVE : ShotgunShellEntity.KIND_BLANK, false, 20);
                                serverLevel.addFreshEntity(preview);
                                spyglassPreviewShellUuid = preview.getUUID();
                            }
                        }
                        notifySeat(serverLevel, seat, Component.literal(
                                live ? "§c[望远镜] 当前膛内是：实弹（红）！" : "§b[望远镜] 当前膛内是：空包弹（蓝）！"));
                    }
                }
            }
            case MILK_BUCKET -> {
                if (!chamber.isEmpty()) {
                    boolean popped = chamber.remove(0);
                    privatePeek[0] = 0;
                    privatePeek[1] = 0;
                    aiKnownShell = 0;
                    ShotgunEntity gun = ensureShotgunSpawned(serverLevel);
                    if (gun != null) {
                        gun.triggerAction(ShotgunEntity.ACTION_PUMP_EJECT);
                    }
                    spawnEjectedShell(serverLevel, popped);
                    sendEffectToAllParticipants(serverLevel, ScreenEffectPayload.EFFECT_ITEM_IMPACT, 0.55f);
                    notifyParticipants(serverLevel, Component.literal(
                            "§f[牛奶桶退弹] 退出了一发 " + (popped ? "§c实弹（红）" : "§b空包弹（蓝）")));
                }
            }
            case HANDSAW -> {
                this.sawedOff = true;
                ShotgunEntity gun = ensureShotgunSpawned(serverLevel);
                if (gun != null) {
                    gun.setSawedOff(true);
                }
                serverLevel.playSound(null, this.worldPosition, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 1.05f, 1.25f);
                serverLevel.playSound(null, this.worldPosition, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.45f, 1.45f);
                serverLevel.sendParticles(ParticleTypes.CRIT,
                        this.worldPosition.getX() + 0.62, this.worldPosition.getY() + 1.12, this.worldPosition.getZ() + 0.5,
                        26, 0.22, 0.10, 0.12, 0.18);
                serverLevel.sendParticles(ParticleTypes.FLAME,
                        this.worldPosition.getX() + 0.62, this.worldPosition.getY() + 1.12, this.worldPosition.getZ() + 0.5,
                        14, 0.18, 0.08, 0.10, 0.06);
                sendEffectToAllParticipants(serverLevel, ScreenEffectPayload.EFFECT_ITEM_IMPACT, 0.95f);
                notifyParticipants(serverLevel, Component.literal("[下界合金手锯] 枪管已锯短！下一发实弹伤害翻倍（2 格）！"));
            }
            case CHAINS -> {
                this.handcuffedSeat = opponent;
                double oppZ = this.worldPosition.getZ() + 0.5 + (opponent == 0 ? 1.05 : -1.05);
                serverLevel.playSound(null, this.worldPosition, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 1.05f, 0.78f);
                serverLevel.playSound(null, this.worldPosition, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.55f, 0.85f);
                serverLevel.sendParticles(ParticleTypes.CRIT,
                        this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.24, oppZ,
                        18, 0.25, 0.12, 0.20, 0.12);
                sendEffectToAllParticipants(serverLevel, ScreenEffectPayload.EFFECT_ITEM_IMPACT, 0.80f);
                notifyParticipants(serverLevel, Component.literal("[铁锁链] " + seatNames[opponent] + " 被锁链束缚，将跳过下一回合！"));
            }
            case GOLDEN_APPLE -> {
                this.seatHp[seat] = Math.min(this.maxHp, this.seatHp[seat] + 1);
                serverLevel.playSound(null, this.worldPosition, SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 1.0f, 1.0f);
                serverLevel.playSound(null, this.worldPosition, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.7f, 1.25f);
                serverLevel.sendParticles(ParticleTypes.HEART,
                        this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.45,
                        this.worldPosition.getZ() + (seat == 0 ? 1.8 : -0.8),
                        8, 0.25, 0.2, 0.25, 0.02);
                serverLevel.sendParticles(ParticleTypes.END_ROD,
                        this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.55,
                        this.worldPosition.getZ() + (seat == 0 ? 1.6 : -0.6),
                        10, 0.20, 0.20, 0.20, 0.04);
                sendEffectToAllParticipants(serverLevel, ScreenEffectPayload.EFFECT_ITEM_IMPACT, 0.50f);
                notifyParticipants(serverLevel, Component.literal("[金苹果] " + seatNames[seat] + " 恢复了 1 格电荷！"));
            }
            case INVERTER -> {
                if (!chamber.isEmpty()) {
                    boolean flipped = !chamber.get(0);
                    chamber.set(0, flipped);
                    if (seat == 1 && aiOpponent && aiKnownShell != 0) {
                        aiKnownShell = flipped ? 1 : 2;
                    } else if (privatePeek[seat] != 0) {
                        privatePeek[seat] = flipped ? 1 : 2;
                    }
                    double invZ = this.worldPosition.getZ() + 0.5 + (seat == 0 ? 1.08 : -1.08);
                    serverLevel.playSound(null, this.worldPosition, SoundEvents.COMPARATOR_CLICK, SoundSource.BLOCKS, 1.0f, 1.25f);
                    serverLevel.playSound(null, this.worldPosition, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 0.55f, 1.45f);
                    serverLevel.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                            this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.62, invZ,
                            20, 0.20, 0.16, 0.20, 0.12);
                    sendEffectToAllParticipants(serverLevel, ScreenEffectPayload.EFFECT_ITEM_IMPACT, 0.75f);
                    notifyParticipants(serverLevel, Component.literal("[红石逆转器] 当前膛内子弹属性已悄然翻转！"));
                }
            }
            case ENDER_PEARL -> {
                List<Integer> stealable = new ArrayList<>();
                for (int i = 0; i < MAX_ITEM_SLOTS; i++) {
                    if (itemSlots[opponent][i] != null && itemSlots[opponent][i] != RouletteItemType.ENDER_PEARL) {
                        stealable.add(i);
                    }
                }
                serverLevel.playSound(null, this.worldPosition, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 1.1f);
                serverLevel.sendParticles(ParticleTypes.PORTAL,
                        this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.60, this.worldPosition.getZ() + 0.5,
                        28, 0.30, 0.25, 0.30, 0.16);
                sendEffectToAllParticipants(serverLevel, ScreenEffectPayload.EFFECT_ITEM_IMPACT, 0.80f);
                if (!stealable.isEmpty()) {
                    int stolenSlot = stealable.get(random.nextInt(stealable.size()));
                    RouletteItemType stolen = itemSlots[opponent][stolenSlot];
                    setSlotItem(serverLevel, opponent, stolenSlot, null);
                    notifyParticipants(serverLevel, Component.literal(
                            "§d[窃取末影珍珠] " + seatNames[seat] + " 偷走了 " + seatNames[opponent] + " 的 " + stolen.displayName().getString() + " 并立即发动！"));
                    applyItemEffect(serverLevel, seat, stolen);
                } else {
                    notifyParticipants(serverLevel, Component.literal("§d[窃取末影珍珠] 对手桌上没有可偷取的道具！"));
                }
            }
            case MINI_TOTEM -> {
                this.seatTotem[seat] = true;
                serverLevel.playSound(null, this.worldPosition, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0f, 1.3f);
                serverLevel.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                        this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.65,
                        this.worldPosition.getZ() + 0.5 + (seat == 0 ? 0.94 : -0.94),
                        24, 0.28, 0.28, 0.28, 0.10);
                sendEffectToAllParticipants(serverLevel, ScreenEffectPayload.EFFECT_ITEM_IMPACT, 0.70f);
                notifyParticipants(serverLevel, Component.literal("§e[迷你不死图腾] " + seatNames[seat] + " 展开了免死护盾！"));
            }
        }
        syncBlockAndHud(serverLevel);
    }

    // ==================== Shooting & Pump Resolution ====================

    private void executeShot(ServerLevel serverLevel, int shooterSeat, boolean targetSelf) {
        if (chamber.isEmpty()) {
            this.phase = GamePhase.ROUND_END;
            this.phaseTimer = 10;
            return;
        }
        boolean live = chamber.remove(0);
        privatePeek[0] = 0;
        privatePeek[1] = 0;
        aiKnownShell = 0;

        this.pendingShotShooter = shooterSeat;
        this.pendingShotTargetSelf = targetSelf;
        this.pendingShotWasLive = live;

        ShotgunEntity gun = ensureShotgunSpawned(serverLevel);
        if (gun != null) {
            gun.setHolderSeat(shooterSeat);
            gun.setTargetYaw(shooterSeat == 0 ? 180.0f : 0.0f);
            gun.setPoseState(targetSelf ? ShotgunEntity.POSE_AIM_SELF : ShotgunEntity.POSE_AIM_TARGET);
            gun.triggerAction(live ? ShotgunEntity.ACTION_FIRE_LIVE : ShotgunEntity.ACTION_FIRE_BLANK);
        }

        int victimOnFire = targetSelf ? shooterSeat : (1 - shooterSeat);
        if (live) {
            this.lampFlickerTicks = 10;
            sendEffectToAllParticipants(serverLevel, ScreenEffectPayload.EFFECT_RECOIL, sawedOff ? 1.55f : 1.15f);
            // Instant Buckshot smash-cut to pitch black for a human victim the exact tick the trigger pulls!
            if (!seatTotem[victimOnFire]) {
                sendEffectToSeat(serverLevel, victimOnFire, ScreenEffectPayload.EFFECT_BLACKOUT, 1.0f);
            }
            // Knock AI Dealer / Boss violently backward into the pitch-black North void!
            if (victimOnFire == 1 && this.aiOpponent && !seatTotem[1]) {
                this.dealerKnockbackTicks = 40;
                if (boundBossUuid != null && serverLevel.getEntity(boundBossUuid) instanceof DragonDealerEntity dragon) {
                    dragon.triggerHurtFlash(14);
                    serverLevel.playSound(null, this.worldPosition, SoundEvents.ENDER_DRAGON_HURT, SoundSource.HOSTILE, 0.9f, 1.0f);
                }
                serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE,
                        this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.55, this.worldPosition.getZ() - 1.1,
                        24, 0.35, 0.35, 0.35, 0.06);
                serverLevel.sendParticles(ParticleTypes.ASH,
                        this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.65, this.worldPosition.getZ() - 1.4,
                        30, 0.45, 0.45, 0.45, 0.08);
            }
        } else {
            sendEffectToAllParticipants(serverLevel, ScreenEffectPayload.EFFECT_BLANK_CLICK, 0.65f);
        }

        this.phase = GamePhase.ANIMATING_SHOT;
        this.phaseTimer = live ? 16 : 12;
        syncBlockAndHud(serverLevel);
    }

    private void resolveShotAndPump(ServerLevel serverLevel) {
        int victimSeat = pendingShotTargetSelf ? pendingShotShooter : (1 - pendingShotShooter);
        int dmg = this.sawedOff ? 2 : 1;

        if (pendingShotWasLive) {
            if (seatTotem[victimSeat]) {
                seatTotem[victimSeat] = false;
                serverLevel.playSound(null, this.worldPosition, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0f, 1.0f);
                serverLevel.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                        this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.3,
                        this.worldPosition.getZ() + (victimSeat == 0 ? 1.6 : -0.6),
                        32, 0.35, 0.35, 0.35, 0.15);
                sendEffectToSeat(serverLevel, victimSeat, ScreenEffectPayload.EFFECT_TOTEM_SAVE, 1.0f);
                notifyParticipants(serverLevel, Component.literal("§e[不死图腾触发！] " + seatNames[victimSeat] + " 抵挡了这次致命实弹！"));
            } else {
                seatHp[victimSeat] = Math.max(0, seatHp[victimSeat] - dmg);
                notifyParticipants(serverLevel, Component.literal(
                        "§c[实弹轰击！] " + seatNames[victimSeat] + " 失去 " + dmg + " 格电荷（剩余 " + seatHp[victimSeat] + "/" + maxHp + "）"));
            }
        } else {
            notifyParticipants(serverLevel, Component.literal(
                    "§b[空包弹] 撞针清脆咔哒一声。" + (pendingShotTargetSelf ? " 自射空包弹，继续保留回合！" : "")));
        }

        // Reset sawed-off barrel after shot & rack out spent shell
        this.sawedOff = false;
        ShotgunEntity gun = ensureShotgunSpawned(serverLevel);
        if (gun != null) {
            gun.setSawedOff(false);
            gun.triggerAction(ShotgunEntity.ACTION_PUMP_EJECT);
        }
        spawnEjectedShell(serverLevel, pendingShotWasLive);

        this.phase = GamePhase.ANIMATING_PUMP;
        this.phaseTimer = pendingShotWasLive ? 24 : 16;
        syncBlockAndHud(serverLevel);
    }

    private void finishPumpAndAdvance(ServerLevel serverLevel) {
        // Check match over
        if (seatHp[0] <= 0 || seatHp[1] <= 0) {
            int winnerSeat = seatHp[0] > 0 ? 0 : 1;
            concludeMatch(serverLevel, winnerSeat);
            return;
        }

        // Determine next active turn seat
        boolean keepTurn = !pendingShotWasLive && pendingShotTargetSelf;
        if (!keepTurn) {
            int nextSeat = 1 - pendingShotShooter;
            if (handcuffedSeat == nextSeat) {
                handcuffedSeat = -1;
                notifyParticipants(serverLevel, Component.literal("§7[锁链生效] " + seatNames[nextSeat] + " 跳过本回合！"));
                activeTurnSeat = pendingShotShooter;
            } else {
                activeTurnSeat = nextSeat;
            }
        } else {
            activeTurnSeat = pendingShotShooter;
        }

        // Reload if chamber empty
        if (chamber.isEmpty()) {
            ShotgunEntity gun = ensureShotgunSpawned(serverLevel);
            if (gun != null) {
                gun.setHolderSeat(-1);
                gun.setTargetYaw(-90.0f);
                gun.setPoseState(ShotgunEntity.POSE_IDLE_TABLE);
            }
            this.phase = GamePhase.ROUND_END;
            this.phaseTimer = 26;
            setStatus("弹匣清空，准备下一轮满弹装填...");
            syncBlockAndHud(serverLevel);
            return;
        }

        enterTurnIdle(serverLevel);
    }

    private void concludeMatch(ServerLevel serverLevel, int winnerSeat) {
        ShotgunEntity gun = ensureShotgunSpawned(serverLevel);
        if (gun != null) {
            gun.setHolderSeat(-1);
            gun.setTargetYaw(-90.0f);
            gun.setPoseState(ShotgunEntity.POSE_IDLE_TABLE);
            gun.setSawedOff(false);
        }
        boolean wasDeathDuel = this.deathDuel;
        this.phase = GamePhase.MATCH_OVER;
        this.phaseTimer = 120; // 6s celebration/reset window

        ServerPlayer seat0Player = getPlayerByUuid(serverLevel, seatPlayerUuids[0]);

        if (this.aiOpponent) {
            if (winnerSeat == 0) {
                serverLevel.playSound(null, this.worldPosition, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0f, 1.0f);
                sendEffectToSeat(serverLevel, 0, ScreenEffectPayload.EFFECT_MATCH_VICTORY, 1.0f);
                String bossResult = releaseBoundBoss(serverLevel, true, wasDeathDuel, seat0Player);
                if (wasDeathDuel) {
                    grantBossVictoryTrophy(serverLevel, seat0Player, 2);
                    setStatus("【死亡对决终结】胜者：" + seatNames[0] + "！Boss 已被当场击杀！");
                } else {
                    grantBossVictoryTrophy(serverLevel, seat0Player, 1);
                    setStatus("【对局胜利】" + seatNames[0] + " 胜出！" + bossResult);
                }
            } else {
                serverLevel.playSound(null, this.worldPosition, SoundEvents.WITHER_DEATH, SoundSource.HOSTILE, 0.85f, 0.6f);
                sendEffectToSeat(serverLevel, 0, ScreenEffectPayload.EFFECT_MATCH_DEFEAT, 1.0f);
                releaseBoundBoss(serverLevel, false, false, null);
                if (seat0Player != null) {
                    Vec3 retPos = returnPositions.getOrDefault(seat0Player.getUUID(), seat0Player.position());
                    ResourceKey<Level> retDim = returnDimensions.getOrDefault(seat0Player.getUUID(), serverLevel.dimension());
                    if (wasDeathDuel) {
                        setStatus("【死亡对决终结】" + seatNames[1] + " 获胜！兴奋剂反噬，你已当场毙命（重生收回掉落并回原位）...");
                        BlockshotRoulette.registerMatchDeathRecovery(seat0Player, retDim, retPos);
                        seat0Player.stopRiding();
                        seat0Player.kill();
                    } else if (!seat0Player.isCreative() && !seat0Player.isSpectator()) {
                        float third = Math.max(1.0f, seat0Player.getMaxHealth() / 3.0f);
                        float nextHp = seat0Player.getHealth() - third;
                        seat0Player.hurt(serverLevel.damageSources().magic(), 0.01f);
                        if (nextHp <= 0.0f) {
                            BlockshotRoulette.registerMatchDeathRecovery(seat0Player, retDim, retPos);
                            seat0Player.stopRiding();
                            seat0Player.kill();
                            setStatus("【对局失败】" + seatNames[1] + " 获胜，扣除 1/3 最大生命后致命（重生收回掉落并回原位）！");
                        } else {
                            seat0Player.setHealth(nextHp);
                            setStatus("【对局失败】" + seatNames[1] + " 获胜！你被扣除 1/3 最大生命值！");
                        }
                    } else {
                        setStatus("【对局失败】" + seatNames[1] + " 获胜！（生存模式将扣除 1/3 最大生命值）");
                    }
                } else {
                    setStatus("【对局结束】胜者：" + seatNames[1] + "！");
                }
            }
        } else {
            serverLevel.playSound(null, this.worldPosition, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0f, 1.0f);
            setStatus("【双人对决结束】胜者：" + seatNames[winnerSeat] + "！");
        }

        if (seat0Player != null && returnPositions.containsKey(seat0Player.getUUID())) {
            Component returnBtn = Component.literal("§b§l[点此立即返回原位置]")
                    .setStyle(Style.EMPTY
                            .withColor(ChatFormatting.AQUA)
                            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/roulette return")));
            String prefix = ModDimensions.isRouletteDimension(serverLevel)
                    ? "§7战利品已自动放入背包，6秒后将自动传回原世界，也可 "
                    : "§7拾取完战利品后可 ";
            seat0Player.displayClientMessage(Component.literal(prefix).append(returnBtn), false);
        }

        syncBlockAndHud(serverLevel);
    }

    private void grantBossVictoryTrophy(ServerLevel serverLevel, @Nullable ServerPlayer winner, int bundles) {
        boolean directToInventory = winner != null && winner.isAlive() && ModDimensions.isRouletteDimension(serverLevel);
        for (int b = 0; b < bundles; b++) {
            ItemStack reward = switch (this.bossProfile) {
                case ENDER_DRAGON -> new ItemStack(Items.DRAGON_BREATH, 4);
                case WITHER -> new ItemStack(Items.NETHER_STAR, 1);
                case WARDEN -> new ItemStack(Items.ECHO_SHARD, 4);
                default -> new ItemStack(Items.EMERALD_BLOCK, 2);
            };
            if (directToInventory) {
                if (!winner.getInventory().add(reward)) {
                    winner.drop(reward, false);
                }
            } else {
                ItemEntity drop = new ItemEntity(serverLevel,
                        this.worldPosition.getX() + 0.5,
                        this.worldPosition.getY() + 1.35,
                        this.worldPosition.getZ() + 0.5,
                        reward);
                drop.setDeltaMovement(0, 0.22, 0.08);
                serverLevel.addFreshEntity(drop);
            }
        }
    }

    private String releaseBoundBoss(ServerLevel serverLevel, boolean playerWon, boolean instantKill, @Nullable ServerPlayer winner) {
        UUID localUuid = this.boundBossUuid;
        UUID remoteUuid = this.remoteBossUuid;
        ResourceKey<Level> originDim = this.bossOriginDimension;
        Vec3 originPos = this.bossOriginPos;
        boolean wasSpawnedDealer = this.spawnedDefaultDealer;

        this.boundBossUuid = null;
        this.remoteBossUuid = null;
        this.bossOriginDimension = null;
        this.bossOriginPos = null;
        this.spawnedDefaultDealer = false;

        // Clean up visual Dealer proxy if one was spawned
        if (localUuid != null && wasSpawnedDealer) {
            Entity proxy = serverLevel.getEntity(localUuid);
            if (proxy != null) {
                if (playerWon) {
                    serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE,
                            proxy.getX(), proxy.getY() + 1.2, proxy.getZ(),
                            32, 0.35, 0.55, 0.35, 0.05);
                }
                proxy.discard();
            }
            if (remoteUuid == null) {
                return "恶魔庄家已溃散，战利品已发放！";
            }
        }

        // Resolve remote Boss (e.g. Ender Dragon staying in The End):
        // Queue settlement via BlockshotRoulette so chunks are guaranteed loaded AND the player witnesses
        // the Ender Dragon's death explosion / 1/3 HP drop live the moment they return to The End!
        if (remoteUuid != null && originDim != null && serverLevel.getServer() != null) {
            boolean isDragon = (this.bossProfile == BossProfile.ENDER_DRAGON);
            UUID winnerUuid = winner != null ? winner.getUUID() : null;
            BlockshotRoulette.queueRemoteBossSettlement(
                    originDim, remoteUuid, isDragon, originPos,
                    playerWon, instantKill, winnerUuid,
                    bossOriginallyInvulnerable, bossOriginallyNoAi);
            if (playerWon) {
                return instantKill
                        ? seatNames[1] + " 将在你返回原世界时当场陨落！"
                        : seatNames[1] + " 将在你返回原世界时扣除 1/3 最大生命！";
            }
            return "对手已释放！";
        }

        Entity targetEntity = (localUuid != null && !wasSpawnedDealer) ? serverLevel.getEntity(localUuid) : null;
        if (!(targetEntity instanceof LivingEntity living) || !living.isAlive()) {
            return "战利品已发放！";
        }

        String resultMsg = BlockshotRoulette.applyBossOutcome(
                serverLevel, living, playerWon, instantKill, winner,
                bossOriginallyInvulnerable, bossOriginallyNoAi, seatNames[1]);
        boolean bossSurvived = living.isAlive()
                && !(living instanceof EnderDragon d
                        && d.getPhaseManager().getCurrentPhase().getPhase()
                                == net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.DYING);

        // If the Boss was brought into the dedicated Roulette Room dimension and survived, return it cleanly to its origin world!
        if (bossSurvived && originDim != null && !originDim.equals(serverLevel.dimension())
                && serverLevel.getServer() != null) {
            ServerLevel homeLevel = serverLevel.getServer().getLevel(originDim);
            if (homeLevel != null && originPos != null) {
                DimensionTransition back = new DimensionTransition(
                        homeLevel, originPos, Vec3.ZERO, living.getYRot(), living.getXRot(), DimensionTransition.DO_NOTHING);
                living.changeDimension(back);
            }
        }
        return resultMsg.isEmpty() ? "战利品已发放！" : resultMsg;
    }

    /**
     * Spawns a towering skeletal Buckshot-style Dealer across the North edge of the table
     * whenever playing PvE without an externally bound F7 mob!
     */
    private void ensureDealerPresent(ServerLevel serverLevel) {
        if (!this.aiOpponent) {
            return;
        }
        // Always sweep any leftover/orphaned spawned dealer WitherSkeletons or DragonDealers from earlier sessions!
        sweepOrphanedDealers(serverLevel);
        if (boundBossUuid != null) {
            Entity existing = serverLevel.getEntity(boundBossUuid);
            if (existing != null && existing.isAlive()) {
                return;
            }
        }
        // Use the authentic scaled vanilla Ender Dragon model when fighting Ender Dragon!
        if (this.bossProfile == BossProfile.ENDER_DRAGON) {
            DragonDealerEntity dragon = ModEntities.DRAGON_DEALER.get().create(serverLevel);
            if (dragon != null) {
                dragon.setPos(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 1.55, this.worldPosition.getZ() + 0.5 - 4.0);
                dragon.setTablePos(this.worldPosition);
                this.boundBossUuid = dragon.getUUID();
                this.spawnedDefaultDealer = true;
                this.dealerEmergenceTicks = 24;
                serverLevel.addFreshEntity(dragon);
                serverLevel.playSound(null, this.worldPosition, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 0.55f, 1.0f);
            }
            return;
        }
        WitherSkeleton dealer = EntityType.WITHER_SKELETON.create(serverLevel);
        if (dealer != null) {
            dealer.setPos(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.02, this.worldPosition.getZ() + 0.5 - 3.4);
            dealer.setYRot(0.0f);
            dealer.setYHeadRot(0.0f);
            dealer.setYBodyRot(0.0f);
            dealer.setNoAi(true);
            dealer.setSilent(true);
            dealer.setInvulnerable(true);
            dealer.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            dealer.addTag("blockshot_spawned_dealer");
            this.boundBossUuid = dealer.getUUID();
            this.spawnedDefaultDealer = true;
            this.dealerEmergenceTicks = 24;
            serverLevel.addFreshEntity(dealer);
        }
    }

    private void sweepOrphanedDealers(ServerLevel serverLevel) {
        AABB scan = new AABB(this.worldPosition).inflate(8.0);
        for (WitherSkeleton ws : serverLevel.getEntitiesOfClass(WitherSkeleton.class, scan)) {
            if (ws.getTags().contains("blockshot_spawned_dealer") && !isOwnedDealer(ws.getUUID())) {
                ws.discard();
            }
        }
        for (DragonDealerEntity dd : serverLevel.getEntitiesOfClass(DragonDealerEntity.class, scan)) {
            if (!isOwnedDealer(dd.getUUID()) && (dd.getTablePos().equals(this.worldPosition) || dd.getTablePos().equals(BlockPos.ZERO))) {
                dd.discard();
            }
        }
    }

    private void tickDealerChoreography(ServerLevel serverLevel) {
        if (boundBossUuid == null) {
            return;
        }
        Entity entity = serverLevel.getEntity(boundBossUuid);
        if (entity == null || !entity.isAlive() || entity instanceof EnderDragon) {
            return;
        }

        // Dedicated hovering choreography for the scaled vanilla Ender Dragon across the North side of the table!
        if (entity instanceof DragonDealerEntity dragon) {
            double baseX = this.worldPosition.getX() + 0.5;
            double baseY = this.worldPosition.getY() + 1.55;
            double baseZ = this.worldPosition.getZ() + 0.5 - 2.42;
            float pitch = -4.0f;
            float headYaw = 0.0f;
            double nx = baseX;
            double ny = baseY;
            double nz = baseZ;

            if (dealerKnockbackTicks > 0) {
                dealerKnockbackTicks--;
                if (dealerKnockbackTicks >= 16) {
                    double t = Math.min(1.0, (40 - dealerKnockbackTicks) / 5.0);
                    nz = Mth.lerp(t, baseZ, this.worldPosition.getZ() + 0.5 - 4.75);
                    ny = Mth.lerp(t, baseY, baseY + 0.40);
                    pitch = -26.0f;
                } else {
                    double t = 1.0 - (dealerKnockbackTicks / 16.0);
                    nz = Mth.lerp(t, this.worldPosition.getZ() + 0.5 - 4.75, baseZ);
                    ny = Mth.lerp(t, baseY + 0.40, baseY);
                    pitch = Mth.lerp((float) t, 18.0f, 8.0f);
                    if (dealerKnockbackTicks == 15) {
                        serverLevel.playSound(null, this.worldPosition, SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 0.85f, 0.9f);
                    }
                }
            } else if (dealerEmergenceTicks > 0) {
                dealerEmergenceTicks--;
                double t = 1.0 - (dealerEmergenceTicks / 28.0);
                nz = Mth.lerp(Mth.clamp(t, 0.0, 1.0), this.worldPosition.getZ() + 0.5 - 4.2, baseZ);
            } else if (this.phase == GamePhase.ANIMATING_ITEM && this.pendingItemSeat == 1
                    && this.pendingItemSlot >= 0 && this.pendingItemSlot < MAX_ITEM_SLOTS) {
                nx = baseX + SLOT_X_OFFSETS[this.pendingItemSlot] * 0.55;
                nz = baseZ + 0.34;
                pitch = 20.0f;
                headYaw = (float) (-SLOT_X_OFFSETS[this.pendingItemSlot] * 16.0);
            } else if ((this.phase == GamePhase.HOLDING_GUN || this.phase == GamePhase.ANIMATING_SHOT) && this.activeTurnSeat == 1) {
                nz = baseZ + 0.40;
                ny = baseY - 0.08;
                pitch = this.pendingShotTargetSelf ? -18.0f : 6.0f;
            }
            dragon.setPos(nx, ny, nz);
            dragon.setHeadAngles(headYaw, pitch);
            return;
        }

        if (!(entity instanceof LivingEntity boss)) {
            return;
        }
        double baseX = this.worldPosition.getX() + 0.5;
        double baseY = this.worldPosition.getY() + 0.02;
        double baseZ = this.worldPosition.getZ() + 0.5 - 2.12;
        float pitch = 10.0f;
        float headYaw = 0.0f;

        if (dealerKnockbackTicks > 0) {
            dealerKnockbackTicks--;
            if (dealerKnockbackTicks >= 16) {
                // Violently blown backward deep into the pitch-black North void!
                double t = Math.min(1.0, (40 - dealerKnockbackTicks) / 5.0);
                double kz = Mth.lerp(t, baseZ, this.worldPosition.getZ() + 0.5 - 4.35);
                boss.teleportTo(baseX, baseY, kz);
                pitch = -28.0f;
            } else {
                // Eerily stalks back out of the pitch-black darkness to the table edge!
                double t = 1.0 - (dealerKnockbackTicks / 16.0);
                double kz = Mth.lerp(t, this.worldPosition.getZ() + 0.5 - 4.35, baseZ);
                boss.teleportTo(baseX, baseY, kz);
                pitch = Mth.lerp((float) t, 22.0f, 10.0f);
                if (dealerKnockbackTicks == 15) {
                    serverLevel.playSound(null, this.worldPosition, SoundEvents.WITHER_SKELETON_STEP, SoundSource.HOSTILE, 0.9f, 0.55f);
                }
            }
        } else if (dealerEmergenceTicks > 0) {
            dealerEmergenceTicks--;
            double t = 1.0 - (dealerEmergenceTicks / 28.0);
            double ez = Mth.lerp(Mth.clamp(t, 0.0, 1.0), this.worldPosition.getZ() + 0.5 - 3.6, baseZ);
            boss.teleportTo(baseX, baseY, ez);
        } else if (this.phase == GamePhase.ANIMATING_ITEM && this.pendingItemSeat == 1
                && this.pendingItemSlot >= 0 && this.pendingItemSlot < MAX_ITEM_SLOTS) {
            double slotX = baseX + SLOT_X_OFFSETS[this.pendingItemSlot] * 0.55;
            boss.teleportTo(slotX, baseY, baseZ + 0.26);
            pitch = 24.0f;
            headYaw = (float) (-SLOT_X_OFFSETS[this.pendingItemSlot] * 18.0);
        } else if ((this.phase == GamePhase.HOLDING_GUN || this.phase == GamePhase.ANIMATING_SHOT) && this.activeTurnSeat == 1) {
            boss.teleportTo(baseX, baseY, baseZ + 0.28);
            pitch = this.pendingShotTargetSelf ? -20.0f : 6.0f;
        } else {
            boss.teleportTo(baseX, baseY, baseZ);
        }

        boss.setYRot(0.0f);
        boss.setYBodyRot(0.0f);
        boss.setYHeadRot(headYaw);
        boss.setXRot(pitch);
    }

    // ==================== Entity & Room Helpers ====================

    private void seatPlayer(ServerLevel serverLevel, ServerPlayer player, int seat) {
        clearEntityByUuid(serverLevel, seatEntityUuids[seat]);
        SeatEntity seatEntity = ModEntities.SEAT.get().create(serverLevel);
        if (seatEntity != null) {
            double zOff = seat == 0 ? 2.55 : -2.55;
            seatEntity.setPos(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.75, this.worldPosition.getZ() + 0.5 + zOff);
            seatEntity.configure(this.worldPosition, seat);
            serverLevel.addFreshEntity(seatEntity);
            seatEntityUuids[seat] = seatEntity.getUUID();
            seatPlayerUuids[seat] = player.getUUID();
            seatNames[seat] = player.getGameProfile().getName();
            player.teleportTo(serverLevel, seatEntity.getX(), seatEntity.getY() + 0.2, seatEntity.getZ(),
                    seat == 0 ? 180.0f : 0.0f, 18.0f);
            player.startRiding(seatEntity, true);
        }
    }

    @Nullable
    private ShotgunEntity ensureShotgunSpawned(ServerLevel serverLevel) {
        ShotgunEntity existing = (shotgunUuid != null && serverLevel.getEntity(shotgunUuid) instanceof ShotgunEntity gun && gun.isAlive())
                ? gun : null;
        // Sweep any duplicate/orphaned shotgun around this table so Match 2+ can NEVER leave a stuck gun clipping on the felt!
        AABB scan = new AABB(this.worldPosition).inflate(4.5);
        for (ShotgunEntity other : serverLevel.getEntitiesOfClass(ShotgunEntity.class, scan)) {
            if (other != existing && (other.getTablePos().equals(this.worldPosition) || other.getTablePos().equals(BlockPos.ZERO))) {
                other.discard();
            }
        }
        if (existing != null) {
            return existing;
        }
        ShotgunEntity gun = ModEntities.SHOTGUN.get().create(serverLevel);
        if (gun != null) {
            gun.setPos(this.worldPosition.getX() + 0.5, this.worldPosition.getY() + 0.985, this.worldPosition.getZ() + 0.5);
            gun.setTablePos(this.worldPosition);
            gun.setTargetYaw(-90.0f);
            gun.setYRot(-90.0f);
            gun.yRotO = -90.0f;
            shotgunUuid = gun.getUUID();
            serverLevel.addFreshEntity(gun);
        }
        return gun;
    }

    private void clearAllShotgunsAroundTable(ServerLevel serverLevel) {
        clearEntityByUuid(serverLevel, shotgunUuid);
        shotgunUuid = null;
        AABB scan = new AABB(this.worldPosition).inflate(4.5);
        for (ShotgunEntity gun : serverLevel.getEntitiesOfClass(ShotgunEntity.class, scan)) {
            if (gun.getTablePos().equals(this.worldPosition) || gun.getTablePos().equals(BlockPos.ZERO)) {
                gun.discard();
            }
        }
    }

    private void sweepOrphanedTableEntities(ServerLevel serverLevel) {
        AABB scan = new AABB(this.worldPosition).inflate(5.0);
        for (WaiverEntity w : serverLevel.getEntitiesOfClass(WaiverEntity.class, scan)) {
            if (w.getTablePos().equals(this.worldPosition) || w.getTablePos().equals(BlockPos.ZERO)) {
                w.discard();
            }
        }
        for (TablePropEntity p : serverLevel.getEntitiesOfClass(TablePropEntity.class, scan)) {
            if (p.getTablePos().equals(this.worldPosition) || p.getTablePos().equals(BlockPos.ZERO)) {
                p.discard();
            }
        }
        for (ShotgunShellEntity sh : serverLevel.getEntitiesOfClass(ShotgunShellEntity.class, scan)) {
            sh.discard();
        }
        sweepOrphanedDealers(serverLevel);
    }

    @Nullable
    private WaiverEntity getWaiver(ServerLevel serverLevel) {
        if (waiverUuid != null && serverLevel.getEntity(waiverUuid) instanceof WaiverEntity waiver && waiver.isAlive()) {
            return waiver;
        }
        return null;
    }

    private void spawnEjectedShell(ServerLevel serverLevel, boolean live) {
        ShotgunEntity gun = ensureShotgunSpawned(serverLevel);
        double x = gun != null ? gun.getX() + 0.18 : this.worldPosition.getX() + 0.68;
        double y = gun != null ? gun.getY() + 0.22 : this.worldPosition.getY() + 1.15;
        double z = gun != null ? gun.getZ() : this.worldPosition.getZ() + 0.5;
        ShotgunShellEntity shell = ModEntities.SHOTGUN_SHELL.get().create(serverLevel);
        if (shell != null) {
            shell.setPos(x, y, z);
            float shellYaw = gun != null ? gun.getYRot() : 180.0f;
            shell.setYRot(shellYaw);
            shell.yRotO = shellYaw;
            shell.configure(live ? ShotgunShellEntity.KIND_LIVE : ShotgunShellEntity.KIND_BLANK, true, 48);
            serverLevel.addFreshEntity(shell);
        }
    }

    private void spawnBossAuraParticles(ServerLevel serverLevel) {
        double bx = this.worldPosition.getX() + 0.5;
        double by = this.worldPosition.getY() + 1.5;
        double bz = this.worldPosition.getZ() - 1.8;
        switch (this.bossProfile) {
            case ENDER_DRAGON -> serverLevel.sendParticles(ParticleTypes.DRAGON_BREATH, bx, by, bz, 4, 0.55, 0.45, 0.35, 0.01);
            case WITHER -> serverLevel.sendParticles(ParticleTypes.SMOKE, bx, by, bz, 5, 0.45, 0.45, 0.35, 0.02);
            case WARDEN -> serverLevel.sendParticles(ParticleTypes.SCULK_SOUL, bx, by, bz, 3, 0.45, 0.35, 0.35, 0.02);
            default -> {}
        }
    }

    private void setSpotlightLit(ServerLevel serverLevel, boolean lit) {
        BlockPos lampPos = this.linkedLampPos != null ? this.linkedLampPos : this.worldPosition.above(5);
        BlockState state = serverLevel.getBlockState(lampPos);
        if (state.getBlock() instanceof RedstoneLampBlock && state.getValue(RedstoneLampBlock.LIT) != lit) {
            serverLevel.setBlock(lampPos, state.setValue(RedstoneLampBlock.LIT, lit), Block.UPDATE_ALL);
        }
    }

    public void resetMatch(ServerLevel serverLevel) {
        resetMatchInternal(serverLevel, true);
    }

    private void resetMatchInternal(ServerLevel serverLevel, boolean clearBossBinding) {
        clearAllItems(serverLevel);
        clearPreviewShells(serverLevel);
        clearEntityByUuid(serverLevel, spyglassPreviewShellUuid);
        spyglassPreviewShellUuid = null;
        clearEntityByUuid(serverLevel, waiverUuid);
        waiverUuid = null;
        clearAllShotgunsAroundTable(serverLevel);
        sweepOrphanedTableEntities(serverLevel);
        this.pendingItemType = null;
        this.pendingItemApplied = false;
        this.gunPickupSafetyTicks = 0;
        if (clearBossBinding) {
            releaseBoundBoss(serverLevel, false, false, null);
            this.bossProfile = BossProfile.DEALER;
            this.aiOpponent = true;
            this.seatNames[1] = "DEALER";
        }
        for (int i = 0; i < 2; i++) {
            Entity seat = seatEntityUuids[i] != null ? serverLevel.getEntity(seatEntityUuids[i]) : null;
            if (seat != null) {
                seat.ejectPassengers();
                seat.discard();
            }
            seatEntityUuids[i] = null;
            seatPlayerUuids[i] = null;
            seatTotem[i] = false;
            privatePeek[i] = 0;
        }
        ShotgunEntity gun = ensureShotgunSpawned(serverLevel);
        if (gun != null) {
            gun.setSawedOff(false);
            gun.setHolderSeat(-1);
            gun.setPoseState(ShotgunEntity.POSE_IDLE_TABLE);
            gun.setTargetYaw(-90.0f);
        }
        chamber.clear();
        this.sawedOff = false;
        this.handcuffedSeat = -1;
        this.aiKnownShell = 0;
        this.dealerKnockbackTicks = 0;
        this.dealerEmergenceTicks = 0;
        this.lampFlickerTicks = 0;
        this.hatchOpen = false;
        this.trayPresent = false;
        this.deathDuel = false;
        this.roundNumber = 0;
        this.phase = GamePhase.WAITING;
        this.phaseTimer = 0;
        setStatus("右键赌桌入座，或踹开恶魔之门开始（开局前服兴奋剂可进入死亡对决）");
        syncBlockAndHud(serverLevel);
    }

    public void cleanupAllMatchEntities() {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return;
        }
        resetMatchInternal(serverLevel, true);
        clearAllShotgunsAroundTable(serverLevel);
    }

    private void clearAllItems(ServerLevel serverLevel) {
        for (int s = 0; s < 2; s++) {
            for (int i = 0; i < MAX_ITEM_SLOTS; i++) {
                clearEntityByUuid(serverLevel, propEntityUuids[s][i]);
                propEntityUuids[s][i] = null;
                itemSlots[s][i] = null;
            }
        }
    }

    private void clearPreviewShells(ServerLevel serverLevel) {
        for (UUID uuid : previewShellUuids) {
            clearEntityByUuid(serverLevel, uuid);
        }
        previewShellUuids.clear();
    }

    private void clearEntityByUuid(ServerLevel serverLevel, @Nullable UUID uuid) {
        if (uuid == null) {
            return;
        }
        Entity entity = serverLevel.getEntity(uuid);
        if (entity != null) {
            entity.discard();
        }
    }

    private int countRemaining(boolean live) {
        int count = 0;
        for (boolean shell : chamber) {
            if (shell == live) {
                count++;
            }
        }
        return count;
    }

    @Nullable
    private ServerPlayer getPlayerByUuid(ServerLevel serverLevel, @Nullable UUID uuid) {
        if (uuid == null) {
            return null;
        }
        return serverLevel.getServer().getPlayerList().getPlayer(uuid);
    }

    private void notifySeat(ServerLevel serverLevel, int seat, Component msg) {
        // Route directly to the bottom-center Vintage CRT TV typewriter HUD instead of chat!
        setStatus(msg.getString());
        broadcastHud(serverLevel);
    }

    private void notifyParticipants(ServerLevel serverLevel, Component msg) {
        // Route directly to the bottom-center Vintage CRT TV typewriter HUD instead of chat!
        setStatus(msg.getString());
        broadcastHud(serverLevel);
    }

    private void sendEffectToSeat(ServerLevel serverLevel, int seat, int effectType, float intensity) {
        ServerPlayer player = getPlayerByUuid(serverLevel, seatPlayerUuids[seat]);
        if (player != null) {
            PacketDistributor.sendToPlayer(player, new ScreenEffectPayload(effectType, intensity));
        }
    }

    private void sendEffectToAllParticipants(ServerLevel serverLevel, int effectType, float intensity) {
        for (int i = 0; i < 2; i++) {
            sendEffectToSeat(serverLevel, i, effectType, intensity);
        }
    }

    private void syncBlockAndHud(ServerLevel serverLevel) {
        syncBlockToClients();
        broadcastHud(serverLevel);
    }

    private void syncBlockToClients() {
        setChanged();
        if (this.level != null && !this.level.isClientSide) {
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    private void broadcastHud(ServerLevel serverLevel) {
        AABB area = new AABB(this.worldPosition).inflate(12.0);
        List<ServerPlayer> nearby = serverLevel.getEntitiesOfClass(ServerPlayer.class, area);
        for (ServerPlayer player : nearby) {
            int localSeat = getSeatOfPlayer(player.getUUID());
            int peek = localSeat >= 0 ? privatePeek[localSeat] : 0;
            TableHudSyncPayload payload = new TableHudSyncPayload(
                    this.worldPosition,
                    this.phase.ordinal(),
                    this.activeTurnSeat,
                    localSeat,
                    this.seatNames[0],
                    this.seatNames[1],
                    this.seatHp[0],
                    this.seatHp[1],
                    this.maxHp,
                    this.lastRevealedLive,
                    this.lastRevealedBlank,
                    this.chamber.size(),
                    this.sawedOff,
                    this.handcuffedSeat,
                    this.seatTotem[0],
                    this.seatTotem[1],
                    peek,
                    this.deathDuel,
                    this.statusMessageSeq,
                    this.statusMessage
            );
            PacketDistributor.sendToPlayer(player, payload);
        }
    }

    // ==================== GeckoLib Controllers ====================

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<RouletteTableBlockEntity> hatchController = new AnimationController<>(this, "hatch", 2, state -> {
            if (this.hatchOpen) {
                this.clientSeenHatchOpen = true;
                return state.setAndContinue(ANIM_HATCH_OPEN);
            }
            return this.clientSeenHatchOpen ? state.setAndContinue(ANIM_HATCH_CLOSE) : PlayState.STOP;
        });
        hatchController.setSoundKeyframeHandler(event -> {
            if (this.level == null || !this.level.isClientSide) {
                return;
            }
            SoundEvent sound = ModSounds.byKeyframeName(event.getKeyframeData().getSound());
            if (sound != null) {
                this.level.playLocalSound(
                        this.worldPosition.getX() + 0.5,
                        this.worldPosition.getY() + 1.0,
                        this.worldPosition.getZ() + 0.5,
                        sound, SoundSource.BLOCKS, 1.0f, 1.0f, false);
            }
        });

        AnimationController<RouletteTableBlockEntity> trayController = new AnimationController<>(this, "tray", 2, state -> {
            if (this.trayPresent) {
                this.clientSeenTrayPresent = true;
                return state.setAndContinue(ANIM_TRAY_PRESENT);
            }
            return this.clientSeenTrayPresent ? state.setAndContinue(ANIM_TRAY_HIDE) : PlayState.STOP;
        });

        AnimationController<RouletteTableBlockEntity> idleController = new AnimationController<>(this, "idle", 0, state ->
                state.setAndContinue(ANIM_IDLE));

        controllers.add(hatchController, trayController, idleController);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    // ==================== Persistence ====================

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("HatchOpen", this.hatchOpen);
        tag.putBoolean("TrayPresent", this.trayPresent);
        tag.putString("BossProfile", this.bossProfile.getId());
        if (this.linkedDoorPos != null) {
            tag.putInt("DoorX", linkedDoorPos.getX());
            tag.putInt("DoorY", linkedDoorPos.getY());
            tag.putInt("DoorZ", linkedDoorPos.getZ());
        }
        if (this.linkedLampPos != null) {
            tag.putInt("LampX", linkedLampPos.getX());
            tag.putInt("LampY", linkedLampPos.getY());
            tag.putInt("LampZ", linkedLampPos.getZ());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.hatchOpen = tag.getBoolean("HatchOpen");
        this.trayPresent = tag.getBoolean("TrayPresent");
        if (tag.contains("BossProfile")) {
            this.bossProfile = BossProfile.byId(tag.getString("BossProfile"));
        }
        if (tag.contains("DoorX")) {
            this.linkedDoorPos = new BlockPos(tag.getInt("DoorX"), tag.getInt("DoorY"), tag.getInt("DoorZ"));
        }
        if (tag.contains("LampX")) {
            this.linkedLampPos = new BlockPos(tag.getInt("LampX"), tag.getInt("LampY"), tag.getInt("LampZ"));
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
