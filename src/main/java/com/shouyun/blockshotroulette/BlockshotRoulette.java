package com.shouyun.blockshotroulette;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import com.shouyun.blockshotroulette.block.RouletteTableBlockEntity;
import com.shouyun.blockshotroulette.command.RouletteCommands;
import com.shouyun.blockshotroulette.entity.SeatEntity;
import com.shouyun.blockshotroulette.game.GamePhase;
import com.shouyun.blockshotroulette.item.BossContractItem;
import com.shouyun.blockshotroulette.network.ModNetworking;
import com.shouyun.blockshotroulette.registry.ModBlockEntities;
import com.shouyun.blockshotroulette.registry.ModBlocks;
import com.shouyun.blockshotroulette.registry.ModDimensions;
import com.shouyun.blockshotroulette.registry.ModEntities;
import com.shouyun.blockshotroulette.registry.ModItems;
import com.shouyun.blockshotroulette.registry.ModSounds;

@Mod(BlockshotRoulette.MODID)
public class BlockshotRoulette {
    public static final String MODID = "blockshotroulette";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static final class DeathRecovery {
        final ResourceKey<Level> dimension;
        final Vec3 returnPos;
        final float yRot;
        final float xRot;
        final List<ItemStack> savedDrops = new ArrayList<>();

        DeathRecovery(ResourceKey<Level> dimension, Vec3 returnPos, float yRot, float xRot) {
            this.dimension = dimension;
            this.returnPos = returnPos;
            this.yRot = yRot;
            this.xRot = xRot;
        }
    }

    private static final String NBT_IN_MATCH = "blockshot_in_match";
    private static final String NBT_RETURN_DIM = "blockshot_return_dim";
    private static final String NBT_RETURN_X = "blockshot_return_x";
    private static final String NBT_RETURN_Y = "blockshot_return_y";
    private static final String NBT_RETURN_Z = "blockshot_return_z";
    private static final String NBT_RETURN_YROT = "blockshot_return_yrot";
    private static final String NBT_RETURN_XROT = "blockshot_return_xrot";

    private static final class PendingRemoteBossSettlement {
        final ResourceKey<Level> dimension;
        final UUID bossUuid;
        final boolean isEnderDragon;
        @Nullable
        final Vec3 originPos;
        final boolean playerWon;
        final boolean instantKill;
        @Nullable
        final UUID winnerUuid;
        final boolean origInvulnerable;
        final boolean origNoAi;
        int ageTicks = 0;

        PendingRemoteBossSettlement(ResourceKey<Level> dimension, UUID bossUuid, boolean isEnderDragon,
                                    @Nullable Vec3 originPos, boolean playerWon, boolean instantKill,
                                    @Nullable UUID winnerUuid, boolean origInvulnerable, boolean origNoAi) {
            this.dimension = dimension;
            this.bossUuid = bossUuid;
            this.isEnderDragon = isEnderDragon;
            this.originPos = originPos;
            this.playerWon = playerWon;
            this.instantKill = instantKill;
            this.winnerUuid = winnerUuid;
            this.origInvulnerable = origInvulnerable;
            this.origNoAi = origNoAi;
        }
    }

    private static final Map<UUID, DeathRecovery> PENDING_DEATH_RECOVERIES = new ConcurrentHashMap<>();
    private static final Map<UUID, DeathRecovery> GLOBAL_RETURN_LOCATIONS = new ConcurrentHashMap<>();
    private static final List<PendingRemoteBossSettlement> PENDING_BOSS_SETTLEMENTS = new CopyOnWriteArrayList<>();

    public static void queueRemoteBossSettlement(ResourceKey<Level> dimension, UUID bossUuid, boolean isEnderDragon,
                                                 @Nullable Vec3 originPos, boolean playerWon, boolean instantKill,
                                                 @Nullable UUID winnerUuid, boolean origInvulnerable, boolean origNoAi) {
        PENDING_BOSS_SETTLEMENTS.add(new PendingRemoteBossSettlement(
                dimension, bossUuid, isEnderDragon, originPos, playerWon, instantKill,
                winnerUuid, origInvulnerable, origNoAi));
    }

    /**
     * Applies victory/defeat settlement cleanly to any Boss, including vanilla EnderDragon's special
     * multi-part damage & EnderDragonPhase.DYING flow!
     */
    public static String applyBossOutcome(ServerLevel targetLevel, LivingEntity living, boolean playerWon,
                                          boolean instantKill, @Nullable ServerPlayer winner,
                                          boolean origInvulnerable, boolean origNoAi, String displayName) {
        living.setInvulnerable(origInvulnerable);
        if (living instanceof Mob mob) {
            mob.setNoAi(origNoAi);
        }
        if (!playerWon) {
            return "";
        }

        DamageSource src = winner != null
                ? targetLevel.damageSources().playerAttack(winner)
                : targetLevel.damageSources().genericKill();

        if (living instanceof EnderDragon dragon) {
            dragon.setInvulnerable(false);
            dragon.setNoAi(false);
            if (instantKill) {
                dragon.nearestCrystal = null;
                dragon.hurt(dragon.head, src, dragon.getMaxHealth() * 10.0f);
                dragon.getPhaseManager().setPhase(EnderDragonPhase.DYING);
                dragon.setHealth(0.0f);
                return "末影龙已被死亡对决直接击杀！";
            }
            float third = Math.max(1.0f, dragon.getMaxHealth() / 3.0f);
            float nextHp = dragon.getHealth() - third;
            targetLevel.sendParticles(ParticleTypes.EXPLOSION,
                    dragon.getX(), dragon.getY() + 2.0, dragon.getZ(),
                    10, 1.0, 1.0, 1.0, 0.04);
            if (nextHp <= 0.0f) {
                dragon.nearestCrystal = null;
                dragon.hurt(dragon.head, src, dragon.getMaxHealth() * 10.0f);
                dragon.getPhaseManager().setPhase(EnderDragonPhase.DYING);
                dragon.setHealth(0.0f);
                return displayName + " 承受 1/3 重创后彻底陨落！";
            }
            dragon.setHealth(nextHp);
            dragon.hurt(dragon.head, src, 0.01f);
            return displayName + " 被扣除 1/3 最大生命（剩余 " + Math.round(nextHp) + "/" + Math.round(dragon.getMaxHealth()) + "）！";
        }

        if (instantKill) {
            living.setInvulnerable(false);
            living.hurt(src, Float.MAX_VALUE);
            if (living.isAlive()) {
                living.kill();
            }
            return "Boss 已被死亡对决直接击杀！";
        }

        float third = Math.max(1.0f, living.getMaxHealth() / 3.0f);
        float nextHp = living.getHealth() - third;
        targetLevel.sendParticles(ParticleTypes.EXPLOSION,
                living.getX(), living.getY() + 1.2, living.getZ(),
                8, 0.4, 0.4, 0.4, 0.02);
        if (nextHp <= 0.0f) {
            living.setInvulnerable(false);
            living.hurt(src, Float.MAX_VALUE);
            if (living.isAlive()) {
                living.kill();
            }
            return displayName + " 承受 1/3 重创后彻底倒下！";
        }
        living.hurt(targetLevel.damageSources().magic(), 0.01f);
        living.setHealth(nextHp);
        return displayName + " 被扣除 1/3 最大生命（剩余 " + Math.round(nextHp) + "/" + Math.round(living.getMaxHealth()) + "）！";
    }

    public static void savePlayerReturnLocation(ServerPlayer player) {
        if (ModDimensions.isRouletteDimension(player.level())) {
            player.getPersistentData().putBoolean(NBT_IN_MATCH, true);
            return;
        }
        ResourceKey<Level> dim = player.level().dimension();
        Vec3 pos = player.position();
        float yRot = player.getYRot();
        float xRot = player.getXRot();
        GLOBAL_RETURN_LOCATIONS.put(player.getUUID(), new DeathRecovery(dim, pos, yRot, xRot));

        CompoundTag data = player.getPersistentData();
        data.putBoolean(NBT_IN_MATCH, true);
        data.putString(NBT_RETURN_DIM, dim.location().toString());
        data.putDouble(NBT_RETURN_X, pos.x);
        data.putDouble(NBT_RETURN_Y, pos.y);
        data.putDouble(NBT_RETURN_Z, pos.z);
        data.putFloat(NBT_RETURN_YROT, yRot);
        data.putFloat(NBT_RETURN_XROT, xRot);
    }

    public static void clearPlayerReturnLocation(ServerPlayer player) {
        GLOBAL_RETURN_LOCATIONS.remove(player.getUUID());
        CompoundTag data = player.getPersistentData();
        data.remove(NBT_IN_MATCH);
        data.remove(NBT_RETURN_DIM);
        data.remove(NBT_RETURN_X);
        data.remove(NBT_RETURN_Y);
        data.remove(NBT_RETURN_Z);
        data.remove(NBT_RETURN_YROT);
        data.remove(NBT_RETURN_XROT);
    }

    public static boolean teleportPlayerToGlobalReturn(ServerPlayer player) {
        DeathRecovery saved = GLOBAL_RETURN_LOCATIONS.remove(player.getUUID());
        if (saved == null) {
            saved = readPersistentReturn(player);
        }
        if (saved == null) {
            return false;
        }
        clearPlayerReturnLocation(player);
        player.stopRiding();
        MinecraftServer server = player.getServer();
        ServerLevel targetLevel = server != null ? server.getLevel(saved.dimension) : player.serverLevel();
        if (targetLevel == null) {
            targetLevel = server != null ? server.overworld() : player.serverLevel();
        }
        player.teleportTo(targetLevel, saved.returnPos.x, saved.returnPos.y + 0.1, saved.returnPos.z,
                saved.yRot, saved.xRot);
        return true;
    }

    private static DeathRecovery readPersistentReturn(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(NBT_RETURN_DIM) || !data.contains(NBT_RETURN_X)) {
            return null;
        }
        ResourceLocation dimId = ResourceLocation.tryParse(data.getString(NBT_RETURN_DIM));
        if (dimId == null) {
            return null;
        }
        ResourceKey<Level> dim = ResourceKey.create(Registries.DIMENSION, dimId);
        Vec3 pos = new Vec3(data.getDouble(NBT_RETURN_X), data.getDouble(NBT_RETURN_Y), data.getDouble(NBT_RETURN_Z));
        return new DeathRecovery(dim, pos, data.getFloat(NBT_RETURN_YROT), data.getFloat(NBT_RETURN_XROT));
    }

    public static void registerMatchDeathRecovery(ServerPlayer player, ResourceKey<Level> dimension, Vec3 returnPos) {
        PENDING_DEATH_RECOVERIES.put(player.getUUID(),
                new DeathRecovery(dimension, returnPos, player.getYRot(), player.getXRot()));
    }

    public BlockshotRoulette(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(ModNetworking::registerPayloads);

        ModBlocks.BLOCKS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModEntities.ENTITIES.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModItems.CREATIVE_TABS.register(modEventBus);
        ModSounds.SOUND_EVENTS.register(modEventBus);

        NeoForge.EVENT_BUS.register(this);
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        LOGGER.info("Blockshot Roulette initialized with GeckoLib 4 tabletop engine.");
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        RouletteCommands.register(event.getDispatcher());
    }

    @SubscribeEvent
    public void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!event.getLevel().isClientSide
                && event.getTarget() instanceof PartEntity<?>
                && event.getItemStack().getItem() instanceof BossContractItem) {
            var result = BossContractItem.bindEntity(event.getItemStack(), event.getEntity(), event.getTarget(), event.getHand());
            if (result.consumesAction()) {
                event.setCancellationResult(result);
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getEntity().getVehicle() instanceof SeatEntity) {
            event.setCanceled(true);
            return;
        }
        if (event.getLevel().getBlockEntity(event.getPos()) instanceof RouletteTableBlockEntity table
                && table.getPhase() != GamePhase.WAITING) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() != null && event.getPlayer().getVehicle() instanceof SeatEntity) {
            event.setCanceled(true);
            return;
        }
        if (event.getLevel().getBlockEntity(event.getPos()) instanceof RouletteTableBlockEntity table
                && table.getPhase() != GamePhase.WAITING) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onAttackEntity(AttackEntityEvent event) {
        if (event.getEntity().getVehicle() instanceof SeatEntity) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onLivingDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        DeathRecovery recovery = PENDING_DEATH_RECOVERIES.get(player.getUUID());
        if (recovery == null && player.getVehicle() instanceof SeatEntity seat) {
            Vec3 retPos = player.position();
            ResourceKey<Level> retDim = player.level().dimension();
            if (player.level().getBlockEntity(seat.getTablePos()) instanceof RouletteTableBlockEntity table) {
                Vec3 savedPos = table.getSavedReturnPos(player.getUUID());
                ResourceKey<Level> savedDim = table.getSavedReturnDimension(player.getUUID());
                if (savedPos != null) {
                    retPos = savedPos;
                }
                if (savedDim != null) {
                    retDim = savedDim;
                }
            }
            recovery = new DeathRecovery(retDim, retPos, player.getYRot(), player.getXRot());
            PENDING_DEATH_RECOVERIES.put(player.getUUID(), recovery);
        }
        if (recovery != null) {
            for (ItemEntity drop : event.getDrops()) {
                ItemStack stack = drop.getItem();
                if (!stack.isEmpty()) {
                    recovery.savedDrops.add(stack.copy());
                }
            }
            event.getDrops().clear();
        }
    }

    @SubscribeEvent
    public void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        DeathRecovery recovery = PENDING_DEATH_RECOVERIES.remove(player.getUUID());
        if (recovery == null) {
            return;
        }
        for (ItemStack stack : recovery.savedDrops) {
            if (!stack.isEmpty() && !player.getInventory().add(stack)) {
                player.drop(stack, false);
            }
        }
        MinecraftServer server = player.getServer();
        ServerLevel targetLevel = server != null ? server.getLevel(recovery.dimension) : player.serverLevel();
        if (targetLevel == null) {
            targetLevel = player.serverLevel();
        }
        player.teleportTo(targetLevel, recovery.returnPos.x, recovery.returnPos.y + 0.1, recovery.returnPos.z,
                recovery.yRot, recovery.xRot);
        clearPlayerReturnLocation(player);
        player.displayClientMessage(Component.literal("§e[恶魔轮盘] 已将掉落物全部收回背包，并送你回到原位！"), true);
    }

    @SubscribeEvent
    public void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (player.getVehicle() instanceof SeatEntity seat
                && player.level().getBlockEntity(seat.getTablePos()) instanceof RouletteTableBlockEntity table) {
            table.abortMatchOnLogout(player);
            return;
        }
        if (ModDimensions.isRouletteDimension(player.level()) || player.getPersistentData().getBoolean(NBT_IN_MATCH)) {
            abortNearbyMatchForPlayer(player.serverLevel(), player);
        }
    }

    @SubscribeEvent
    public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        boolean inRouletteDim = ModDimensions.isRouletteDimension(player.level());
        boolean wasMidMatch = player.getPersistentData().getBoolean(NBT_IN_MATCH);
        if (!inRouletteDim && !wasMidMatch) {
            return;
        }
        if (inRouletteDim) {
            abortNearbyMatchForPlayer(player.serverLevel(), player);
        }
        if (teleportPlayerToGlobalReturn(player)) {
            player.displayClientMessage(Component.literal("§e[恶魔轮盘] 检测到上次对局中途退出，已将你送回原位置！"), true);
            return;
        }
        // Fallback if player somehow ended up in the void roulette dimension with no saved return coords
        clearPlayerReturnLocation(player);
        if (inRouletteDim && player.getServer() != null) {
            ServerLevel overworld = player.getServer().overworld();
            BlockPos spawn = player.getRespawnPosition() != null ? player.getRespawnPosition() : overworld.getSharedSpawnPos();
            player.stopRiding();
            player.teleportTo(overworld, spawn.getX() + 0.5, spawn.getY() + 0.5, spawn.getZ() + 0.5, 0.0f, 0.0f);
            player.displayClientMessage(Component.literal("§e[恶魔轮盘] 已将你送回主世界重生点！"), true);
        }
    }

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        if (PENDING_BOSS_SETTLEMENTS.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        for (PendingRemoteBossSettlement task : PENDING_BOSS_SETTLEMENTS) {
            task.ageTicks++;
            ServerLevel targetLevel = server.getLevel(task.dimension);
            if (targetLevel == null) {
                PENDING_BOSS_SETTLEMENTS.remove(task);
                continue;
            }
            ServerPlayer winner = task.winnerUuid != null ? server.getPlayerList().getPlayer(task.winnerUuid) : null;
            // Wait for the winner to return to the Boss's home dimension so they witness the death / 1/3 HP strike live
            // (with a 15-second fallback so it still executes if they stay away)
            boolean winnerStillInRoulette = winner != null && winner.isAlive()
                    && ModDimensions.isRouletteDimension(winner.level());
            if (winnerStillInRoulette && task.ageTicks < 300) {
                continue;
            }
            if (task.originPos != null) {
                targetLevel.getChunkAt(BlockPos.containing(task.originPos));
            }
            LivingEntity found = null;
            Entity byUuid = targetLevel.getEntity(task.bossUuid);
            if (byUuid instanceof LivingEntity living && living.isAlive()) {
                found = living;
            } else if (task.isEnderDragon) {
                for (EnderDragon dragon : targetLevel.getDragons()) {
                    if (dragon.isAlive()) {
                        found = dragon;
                        break;
                    }
                }
            }
            if (found != null) {
                String msg = applyBossOutcome(targetLevel, found, task.playerWon, task.instantKill, winner,
                        task.origInvulnerable, task.origNoAi, found.getDisplayName().getString());
                if (winner != null && !msg.isEmpty()) {
                    winner.displayClientMessage(Component.literal("§c§l[恶魔轮盘结算] §e" + msg), true);
                }
                PENDING_BOSS_SETTLEMENTS.remove(task);
            } else if (task.ageTicks > 600) {
                // Safety expiry after 30s if the boss was already slain by someone else
                PENDING_BOSS_SETTLEMENTS.remove(task);
            }
        }
    }

    private static void abortNearbyMatchForPlayer(ServerLevel level, ServerPlayer player) {
        BlockPos center = player.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-24, -6, -24), center.offset(24, 6, 24))) {
            if (level.getBlockEntity(pos) instanceof RouletteTableBlockEntity table) {
                if (table.getSeatOfPlayer(player.getUUID()) >= 0
                        || table.isIntroPlayer(player.getUUID())
                        || (ModDimensions.isRouletteDimension(level) && table.getPhase() == GamePhase.WAITING)) {
                    table.abortMatchOnLogout(player);
                }
            }
        }
    }
}
