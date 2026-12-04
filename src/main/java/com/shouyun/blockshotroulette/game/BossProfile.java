package com.shouyun.blockshotroulette.game;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;

import com.shouyun.blockshotroulette.BlockshotRoulette;

/**
 * Defines opponent archetypes for PvE / Boss roulette matches.
 */
public enum BossProfile {
    DEALER("dealer", 6, 0.0f),
    ENDER_DRAGON("ender_dragon", 10, 0.28f),
    WITHER("wither", 8, 0.24f),
    WARDEN("warden", 8, 0.32f),
    CUSTOM_BOSS("custom_boss", 6, 0.18f);

    private final String id;
    private final int defaultMaxHp;
    private final float perkChance;

    BossProfile(String id, int defaultMaxHp, float perkChance) {
        this.id = id;
        this.defaultMaxHp = defaultMaxHp;
        this.perkChance = perkChance;
    }

    public String getId() {
        return id;
    }

    public int getDefaultMaxHp() {
        return defaultMaxHp;
    }

    public float getPerkChance() {
        return perkChance;
    }

    public Component displayName() {
        return Component.translatable("boss." + BlockshotRoulette.MODID + "." + id);
    }

    public static boolean isEligibleBossOrHostile(LivingEntity entity) {
        if (entity instanceof Player) {
            return false;
        }
        return entity instanceof Enemy
                || entity instanceof EnderDragon
                || entity instanceof WitherBoss
                || entity instanceof Warden;
    }

    public static boolean isMajorBoss(LivingEntity entity) {
        return entity instanceof EnderDragon
                || entity instanceof WitherBoss
                || entity instanceof Warden;
    }

    public static BossProfile fromEntity(Entity entity) {
        if (entity instanceof EnderDragon) {
            return ENDER_DRAGON;
        }
        if (entity instanceof WitherBoss) {
            return WITHER;
        }
        if (entity instanceof Warden) {
            return WARDEN;
        }
        return CUSTOM_BOSS;
    }

    public static BossProfile byId(String id) {
        for (BossProfile profile : values()) {
            if (profile.id.equalsIgnoreCase(id)) {
                return profile;
            }
        }
        return DEALER;
    }
}
