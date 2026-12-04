package com.shouyun.blockshotroulette.item;

import java.util.List;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

import com.shouyun.blockshotroulette.network.ScreenEffectPayload;

/**
 * Devil Stimulant: consume before starting a roulette match to arm DEATH DUEL mode
 * (winner kills Boss instantly; loser dies immediately!).
 */
public class StimulantItem extends Item {
    public static final String TAG_DEATH_DUEL_ARMED = "blockshot_death_duel";

    public StimulantItem(Properties properties) {
        super(properties);
    }

    public static boolean isArmed(Player player) {
        return player.getPersistentData().getBoolean(TAG_DEATH_DUEL_ARMED);
    }

    public static boolean consumeArmed(Player player) {
        if (isArmed(player)) {
            player.getPersistentData().putBoolean(TAG_DEATH_DUEL_ARMED, false);
            return true;
        }
        return false;
    }

    public static void armDeathDuel(ServerPlayer player) {
        player.getPersistentData().putBoolean(TAG_DEATH_DUEL_ARMED, true);
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 0, false, false, true));
        ServerLevel level = player.serverLevel();
        level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 1.2f, 1.35f);
        level.playSound(null, player.blockPosition(), SoundEvents.BREWING_STAND_BREW, SoundSource.PLAYERS, 0.8f, 1.45f);
        level.sendParticles(ParticleTypes.CRIMSON_SPORE,
                player.getX(), player.getY() + 1.2, player.getZ(), 24, 0.35, 0.45, 0.35, 0.04);
        PacketDistributor.sendToPlayer(player, new ScreenEffectPayload(ScreenEffectPayload.EFFECT_STIMULANT, 1.0f));
        player.displayClientMessage(
                Component.literal("§4§l[兴奋剂生效] §c下场赌局进入死亡对决：赢则 Boss 即死，输则当场毙命！"),
                true);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 18;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide && entity instanceof ServerPlayer serverPlayer) {
            armDeathDuel(serverPlayer);
            if (!serverPlayer.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("§c开局前服下即可激活【死亡对决】模式"));
        tooltip.add(Component.literal("§e· 玩家获胜：Boss 直接当场击杀"));
        tooltip.add(Component.literal("§4· Boss 获胜：玩家直接当场死亡"));
        tooltip.add(Component.literal("§7（普通模式下胜负双方仅扣除 1/3 最大生命值）"));
    }
}
