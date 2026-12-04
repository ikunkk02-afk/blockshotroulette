package com.shouyun.blockshotroulette.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import com.shouyun.blockshotroulette.block.RouletteTableBlockEntity;
import com.shouyun.blockshotroulette.registry.ModSounds;

/**
 * 3D General Release of Liability waiver that slides across the table for the player to sign and stamp.
 */
public class WaiverEntity extends Entity implements GeoEntity {
    public static final int SIG_WIDTH = 40;
    public static final int SIG_HEIGHT = 14;

    public static final int HOVER_NONE = 0;
    public static final int HOVER_PAPER = 1;
    public static final int HOVER_KEY_CLEAR = 2;
    public static final int HOVER_KEY_ENTER = 3;

    public static final int STATE_SLIDE_TO_PLAYER = 0;
    public static final int STATE_SIGNING_IDLE = 1;
    public static final int STATE_STAMP_CONFIRM = 2;
    public static final int STATE_SLIDE_TO_BOSS = 3;

    private static final RawAnimation ANIM_SLIDE_TO_PLAYER = RawAnimation.begin().thenPlayAndHold("slide_to_player");
    private static final RawAnimation ANIM_SIGNING_IDLE = RawAnimation.begin().thenLoop("signing_idle");
    private static final RawAnimation ANIM_STAMP_CONFIRM = RawAnimation.begin().thenPlayAndHold("stamp_confirm");
    private static final RawAnimation ANIM_SLIDE_TO_BOSS = RawAnimation.begin().thenPlayAndHold("slide_to_boss");

    private static final EntityDataAccessor<BlockPos> TABLE_POS =
            SynchedEntityData.defineId(WaiverEntity.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<Integer> WAIVER_STATE =
            SynchedEntityData.defineId(WaiverEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> SIGNER_NAME =
            SynchedEntityData.defineId(WaiverEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> SIGNATURE_HEX =
            SynchedEntityData.defineId(WaiverEntity.class, EntityDataSerializers.STRING);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    // Client-only live 3D preview state while the player types & signs directly in 3D
    private boolean clientLivePreviewActive = false;
    private String clientLiveName = "";
    private String clientLiveHex = "";
    private int clientHoverZone = HOVER_NONE;
    private float clientKeyPulse = 0.0f;

    public WaiverEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
        this.setYRot(180.0f);
        this.yRotO = 180.0f;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(TABLE_POS, BlockPos.ZERO);
        builder.define(WAIVER_STATE, STATE_SLIDE_TO_PLAYER);
        builder.define(SIGNER_NAME, "");
        builder.define(SIGNATURE_HEX, "");
    }

    public void setTablePos(BlockPos pos) {
        this.entityData.set(TABLE_POS, pos);
    }

    public BlockPos getTablePos() {
        return this.entityData.get(TABLE_POS);
    }

    public void setWaiverState(int state) {
        this.entityData.set(WAIVER_STATE, state);
    }

    public int getWaiverState() {
        return this.entityData.get(WAIVER_STATE);
    }

    public void setSignerName(String name) {
        this.entityData.set(SIGNER_NAME, name == null ? "" : name);
    }

    public String getSignerName() {
        return this.entityData.get(SIGNER_NAME);
    }

    public void setSignatureHex(String hex) {
        this.entityData.set(SIGNATURE_HEX, hex == null ? "" : hex);
    }

    public String getSignatureHex() {
        return this.entityData.get(SIGNATURE_HEX);
    }

    public void setClientLivePreview(boolean active, String liveName, String liveHex, int hoverZone) {
        this.clientLivePreviewActive = active;
        this.clientLiveName = liveName == null ? "" : liveName;
        this.clientLiveHex = liveHex == null ? "" : liveHex;
        this.clientHoverZone = hoverZone;
    }

    public void clearClientLivePreview() {
        this.clientLivePreviewActive = false;
        this.clientHoverZone = HOVER_NONE;
    }

    public boolean isClientLivePreviewActive() {
        return this.clientLivePreviewActive;
    }

    public String getEffectiveDisplayName() {
        return this.clientLivePreviewActive ? this.clientLiveName : getSignerName();
    }

    public String getEffectiveSignatureHex() {
        if (this.clientLivePreviewActive && !this.clientLiveHex.isEmpty()) {
            return this.clientLiveHex;
        }
        return getSignatureHex();
    }

    public int getClientHoverZone() {
        return this.clientHoverZone;
    }

    public void triggerClientKeyPulse() {
        this.clientKeyPulse = 1.0f;
    }

    public float consumeAndDecayKeyPulse(float dt) {
        this.clientKeyPulse = Math.max(0.0f, this.clientKeyPulse - dt * 10.0f);
        return this.clientKeyPulse;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<WaiverEntity> controller = new AnimationController<>(this, "main", 2, state -> {
            return switch (getWaiverState()) {
                case STATE_SLIDE_TO_PLAYER -> state.setAndContinue(ANIM_SLIDE_TO_PLAYER);
                case STATE_SIGNING_IDLE -> state.setAndContinue(ANIM_SIGNING_IDLE);
                case STATE_STAMP_CONFIRM -> state.setAndContinue(ANIM_STAMP_CONFIRM);
                case STATE_SLIDE_TO_BOSS -> state.setAndContinue(ANIM_SLIDE_TO_BOSS);
                default -> PlayState.STOP;
            };
        });
        controller.setSoundKeyframeHandler(event -> {
            if (!this.level().isClientSide) {
                return;
            }
            SoundEvent sound = ModSounds.byKeyframeName(event.getKeyframeData().getSound());
            if (sound != null) {
                this.level().playLocalSound(getX(), getY(), getZ(), sound, SoundSource.BLOCKS, 1.0f, 1.0f, false);
            }
        });
        controllers.add(controller);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            BlockPos tp = getTablePos();
            if (!tp.equals(BlockPos.ZERO) && this.level().isLoaded(tp)) {
                if (!(this.level().getBlockEntity(tp) instanceof RouletteTableBlockEntity table)
                        || !table.isOwnedWaiver(this.getUUID())) {
                    this.discard();
                }
            }
        }
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("TableX")) {
            setTablePos(new BlockPos(tag.getInt("TableX"), tag.getInt("TableY"), tag.getInt("TableZ")));
        }
        setWaiverState(tag.getInt("WaiverState"));
        setSignerName(tag.getString("SignerName"));
        setSignatureHex(tag.getString("SignatureHex"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        BlockPos pos = getTablePos();
        tag.putInt("TableX", pos.getX());
        tag.putInt("TableY", pos.getY());
        tag.putInt("TableZ", pos.getZ());
        tag.putInt("WaiverState", getWaiverState());
        tag.putString("SignerName", getSignerName());
        tag.putString("SignatureHex", getSignatureHex());
    }
}
