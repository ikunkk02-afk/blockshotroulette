package com.shouyun.blockshotroulette.block;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import com.shouyun.blockshotroulette.registry.ModBlockEntities;
import com.shouyun.blockshotroulette.registry.ModSounds;

/**
 * GeckoLib block entity for the Devil Door with kick_open / close animations and table linking.
 */
public class DevilDoorBlockEntity extends BlockEntity implements GeoBlockEntity {
    public static final int ANIM_STATE_CLOSED = 0;
    public static final int ANIM_STATE_KICK_OPEN = 1;
    public static final int ANIM_STATE_CLOSING = 2;

    private static final RawAnimation ANIM_CLOSED = RawAnimation.begin().thenLoop("closed");
    private static final RawAnimation ANIM_KICK_OPEN = RawAnimation.begin().thenPlayAndHold("kick_open");
    private static final RawAnimation ANIM_CLOSE = RawAnimation.begin().thenPlayAndHold("close");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    private int animState = ANIM_STATE_CLOSED;
    private int autoCloseTicks = 0;
    @Nullable
    private BlockPos linkedTablePos;

    public DevilDoorBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlockEntities.DEVIL_DOOR.get(), pos, blockState);
    }

    public void setLinkedTablePos(@Nullable BlockPos tablePos) {
        this.linkedTablePos = tablePos;
        setChanged();
    }

    @Nullable
    public BlockPos getLinkedTablePos() {
        return linkedTablePos;
    }

    public int getAnimState() {
        return animState;
    }

    public void onPlayerInteract(ServerPlayer player) {
        if (this.level == null) {
            return;
        }
        RouletteTableBlockEntity table = findLinkedTable();
        if (this.animState == ANIM_STATE_KICK_OPEN) {
            closeDoor();
            return;
        }
        if (table != null) {
            table.onDevilDoorClicked(player, this.worldPosition);
        } else {
            kickOpen(80);
        }
    }

    public void kickOpen(int autoCloseAfterTicks) {
        if (this.level == null) {
            return;
        }
        this.animState = ANIM_STATE_KICK_OPEN;
        this.autoCloseTicks = autoCloseAfterTicks;
        BlockState state = getBlockState();
        if (state.hasProperty(DevilDoorBlock.OPEN)) {
            this.level.setBlock(this.worldPosition, state.setValue(DevilDoorBlock.OPEN, true), Block.UPDATE_ALL);
        }
        syncToClients();
    }

    public void closeDoor() {
        if (this.level == null) {
            return;
        }
        this.animState = ANIM_STATE_CLOSING;
        this.autoCloseTicks = 18;
        BlockState state = getBlockState();
        if (state.hasProperty(DevilDoorBlock.OPEN)) {
            this.level.setBlock(this.worldPosition, state.setValue(DevilDoorBlock.OPEN, false), Block.UPDATE_ALL);
        }
        syncToClients();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DevilDoorBlockEntity be) {
        if (be.autoCloseTicks > 0) {
            be.autoCloseTicks--;
            if (be.autoCloseTicks == 0) {
                if (be.animState == ANIM_STATE_KICK_OPEN) {
                    be.closeDoor();
                } else if (be.animState == ANIM_STATE_CLOSING) {
                    be.animState = ANIM_STATE_CLOSED;
                    be.syncToClients();
                }
            }
        }
    }

    @Nullable
    private RouletteTableBlockEntity findLinkedTable() {
        if (this.level == null) {
            return null;
        }
        if (linkedTablePos != null && this.level.getBlockEntity(linkedTablePos) instanceof RouletteTableBlockEntity table) {
            return table;
        }
        // Standard room offset: door at (7,1,13), table at (7,1,7) => delta (0, 0, -6)
        BlockPos expected = this.worldPosition.offset(0, 0, -6);
        if (this.level.getBlockEntity(expected) instanceof RouletteTableBlockEntity table) {
            this.linkedTablePos = expected;
            return table;
        }
        // Fallback small area scan
        for (BlockPos p : BlockPos.betweenClosed(this.worldPosition.offset(-8, -2, -10), this.worldPosition.offset(8, 2, 10))) {
            if (this.level.getBlockEntity(p) instanceof RouletteTableBlockEntity table) {
                this.linkedTablePos = p.immutable();
                return table;
            }
        }
        return null;
    }

    private void syncToClients() {
        setChanged();
        if (this.level != null && !this.level.isClientSide) {
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<DevilDoorBlockEntity> controller = new AnimationController<>(this, "door", 1, state -> {
            return switch (this.animState) {
                case ANIM_STATE_KICK_OPEN -> state.setAndContinue(ANIM_KICK_OPEN);
                case ANIM_STATE_CLOSING -> state.setAndContinue(ANIM_CLOSE);
                default -> state.setAndContinue(ANIM_CLOSED);
            };
        });
        controller.setSoundKeyframeHandler(event -> {
            if (this.level == null || !this.level.isClientSide) {
                return;
            }
            SoundEvent sound = ModSounds.byKeyframeName(event.getKeyframeData().getSound());
            if (sound != null) {
                this.level.playLocalSound(
                        this.worldPosition.getX() + 0.5,
                        this.worldPosition.getY() + 1.5,
                        this.worldPosition.getZ() + 0.5,
                        sound, SoundSource.BLOCKS, 1.15f, 1.0f, false);
            }
        });
        controllers.add(controller);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("AnimState", this.animState);
        if (this.linkedTablePos != null) {
            tag.putInt("TableX", linkedTablePos.getX());
            tag.putInt("TableY", linkedTablePos.getY());
            tag.putInt("TableZ", linkedTablePos.getZ());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.animState = tag.getInt("AnimState");
        if (tag.contains("TableX")) {
            this.linkedTablePos = new BlockPos(tag.getInt("TableX"), tag.getInt("TableY"), tag.getInt("TableZ"));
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
