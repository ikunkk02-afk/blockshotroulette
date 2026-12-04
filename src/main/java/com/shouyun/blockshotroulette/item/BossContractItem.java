package com.shouyun.blockshotroulette.item;

import java.util.List;
import java.util.UUID;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.entity.PartEntity;

import com.shouyun.blockshotroulette.block.RouletteTableBlockEntity;
import com.shouyun.blockshotroulette.game.BossProfile;

/**
 * Soul contract item used to invite an in-world Boss (Ender Dragon, Wither, Warden, or any Mob)
 * onto Seat 1 of the Roulette Table, or cycle built-in Boss profiles while sneaking.
 */
public class BossContractItem extends Item {
    public BossContractItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (player.level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        return bindLivingEntity(stack, player, target, hand);
    }

    public static InteractionResult bindEntity(ItemStack stack, Player player, Entity target, InteractionHand hand) {
        Entity resolved = target;
        if (target instanceof PartEntity<?> part && part.getParent() instanceof LivingEntity parentLiving) {
            resolved = parentLiving;
        }
        if (!(resolved instanceof LivingEntity living)) {
            return InteractionResult.PASS;
        }
        return bindLivingEntity(stack, player, living, hand);
    }

    private static InteractionResult bindLivingEntity(ItemStack stack, Player player, LivingEntity living, InteractionHand hand) {
        if (!BossProfile.isEligibleBossOrHostile(living)) {
            player.displayClientMessage(
                    Component.literal("§e[恶魔契约] 仅支持与 Boss 或敌对怪物对决（好友可直接右键赌桌入座），不能绑定友好生物！"),
                    true);
            return InteractionResult.FAIL;
        }
        BossProfile profile = BossProfile.fromEntity(living);
        CompoundTag tag = getOrCreateTag(stack);
        tag.putUUID("BossUuid", living.getUUID());
        tag.putString("BossProfile", profile.getId());
        tag.putString("BossName", living.getDisplayName().getString());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        player.setItemInHand(hand, stack);

        player.displayClientMessage(
                Component.literal("§5[恶魔契约] 已锁定对手：" + living.getDisplayName().getString() + "！右键赌桌即可将其请上北席。"),
                false);
        return InteractionResult.CONSUME;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (level instanceof ServerLevel serverLevel
                && context.getPlayer() instanceof ServerPlayer serverPlayer
                && level.getBlockEntity(context.getClickedPos()) instanceof RouletteTableBlockEntity table) {
            CompoundTag tag = getOrCreateTag(context.getItemInHand());
            BossProfile profile = BossProfile.byId(tag.getString("BossProfile"));
            LivingEntity bound = null;
            if (tag.hasUUID("BossUuid")) {
                UUID uuid = tag.getUUID("BossUuid");
                Entity found = serverLevel.getEntity(uuid);
                if (found instanceof LivingEntity living && living.isAlive()) {
                    bound = living;
                }
            }
            table.bindBoss(serverLevel, profile, bound, serverPlayer);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand usedHand) {
        ItemStack stack = player.getItemInHand(usedHand);
        if (!level.isClientSide && player.isShiftKeyDown()) {
            CompoundTag tag = getOrCreateTag(stack);
            BossProfile current = BossProfile.byId(tag.getString("BossProfile"));
            BossProfile[] values = BossProfile.values();
            BossProfile next = values[(current.ordinal() + 1) % values.length];
            tag.remove("BossUuid");
            tag.putString("BossProfile", next.getId());
            tag.putString("BossName", next.displayName().getString());
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            player.displayClientMessage(Component.literal("§5[恶魔契约] 已切换预设对手：" + next.displayName().getString()), true);
            return InteractionResultHolder.success(stack);
        }
        return InteractionResultHolder.pass(stack);
    }

    private static CompoundTag getOrCreateTag(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null ? data.copyTag() : new CompoundTag();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag tag = getOrCreateTag(stack);
        String targetName = tag.contains("BossName") ? tag.getString("BossName") : "未绑定（默认庄家）";
        tooltip.add(Component.literal("§d当前契约对象：§f" + targetName));
        tooltip.add(Component.literal("§7右键任意 Boss/生物绑定目标，再右键赌桌开始对赌"));
        tooltip.add(Component.literal("§7潜行+右键可切换内置 Boss（末影龙/凋灵/监守者/庄家）"));
    }
}
