package com.shouyun.blockshotroulette.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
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
 * 3D animated pump-action shotgun resting on or lifted above the roulette table.
 * Uses dual GeckoLib controllers:
 * - "pose": root posture (idle_table, pickup, aim_target, aim_self, put_down)
 * - "action": gun_body & sub-bones (fire_live, fire_blank, pump_eject, reload_one)
 */
public class ShotgunEntity extends Entity implements GeoEntity {
    public static final int POSE_IDLE_TABLE = 0;
    public static final int POSE_PICKUP = 1;
    public static final int POSE_AIM_TARGET = 2;
    public static final int POSE_AIM_SELF = 3;
    public static final int POSE_PUT_DOWN = 4;

    public static final int ACTION_NONE = 0;
    public static final int ACTION_FIRE_LIVE = 1;
    public static final int ACTION_FIRE_BLANK = 2;
    public static final int ACTION_PUMP_EJECT = 3;
    public static final int ACTION_RELOAD_ONE = 4;

    private static final RawAnimation ANIM_IDLE_TABLE = RawAnimation.begin().thenLoop("idle_table");
    private static final RawAnimation ANIM_PICKUP = RawAnimation.begin().thenPlayAndHold("pickup");
    private static final RawAnimation ANIM_AIM_TARGET = RawAnimation.begin().thenPlayAndHold("aim_target");
    private static final RawAnimation ANIM_AIM_SELF = RawAnimation.begin().thenPlayAndHold("aim_self");
    private static final RawAnimation ANIM_PUT_DOWN = RawAnimation.begin().thenPlayAndHold("put_down");

    private static final RawAnimation ANIM_FIRE_LIVE = RawAnimation.begin().thenPlay("fire_live");
    private static final RawAnimation ANIM_FIRE_BLANK = RawAnimation.begin().thenPlay("fire_blank");
    private static final RawAnimation ANIM_PUMP_EJECT = RawAnimation.begin().thenPlay("pump_eject");
    private static final RawAnimation ANIM_RELOAD_ONE = RawAnimation.begin().thenPlay("reload_one");

    private static final EntityDataAccessor<BlockPos> TABLE_POS =
            SynchedEntityData.defineId(ShotgunEntity.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<Integer> POSE_STATE =
            SynchedEntityData.defineId(ShotgunEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACTION_STATE =
            SynchedEntityData.defineId(ShotgunEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACTION_SEQ =
            SynchedEntityData.defineId(ShotgunEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> SAWED_OFF =
            SynchedEntityData.defineId(ShotgunEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> TARGET_YAW =
            SynchedEntityData.defineId(ShotgunEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> HOLDER_SEAT =
            SynchedEntityData.defineId(ShotgunEntity.class, EntityDataSerializers.INT);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int lastPlayedActionSeq = 0;

    public ShotgunEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
        this.setYRot(-90.0f);
        this.yRotO = -90.0f;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(TABLE_POS, BlockPos.ZERO);
        builder.define(POSE_STATE, POSE_IDLE_TABLE);
        builder.define(ACTION_STATE, ACTION_NONE);
        builder.define(ACTION_SEQ, 0);
        builder.define(SAWED_OFF, false);
        builder.define(TARGET_YAW, -90.0f);
        builder.define(HOLDER_SEAT, -1);
    }

    public void setTablePos(BlockPos pos) {
        this.entityData.set(TABLE_POS, pos);
    }

    public BlockPos getTablePos() {
        return this.entityData.get(TABLE_POS);
    }

    public void setPoseState(int pose) {
        this.entityData.set(POSE_STATE, pose);
    }

    public int getPoseState() {
        return this.entityData.get(POSE_STATE);
    }

    public void triggerAction(int action) {
        this.entityData.set(ACTION_STATE, action);
        this.entityData.set(ACTION_SEQ, this.entityData.get(ACTION_SEQ) + 1);
    }

    public int getActionState() {
        return this.entityData.get(ACTION_STATE);
    }

    public int getActionSeq() {
        return this.entityData.get(ACTION_SEQ);
    }

    public void setSawedOff(boolean sawedOff) {
        this.entityData.set(SAWED_OFF, sawedOff);
    }

    public boolean isSawedOff() {
        return this.entityData.get(SAWED_OFF);
    }

    public void setTargetYaw(float yaw) {
        this.entityData.set(TARGET_YAW, yaw);
    }

    public float getTargetYaw() {
        return this.entityData.get(TARGET_YAW);
    }

    public void setHolderSeat(int seat) {
        this.entityData.set(HOLDER_SEAT, seat);
    }

    public int getHolderSeat() {
        return this.entityData.get(HOLDER_SEAT);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        // When anchored to a roulette table, tick() smoothly interpolates position & yaw from synced data
        if (getTablePos().equals(BlockPos.ZERO)) {
            super.lerpTo(x, y, z, yRot, xRot, steps);
        }
    }

    @Override
    public void tick() {
        super.tick();
        BlockPos tablePos = getTablePos();
        if (!this.level().isClientSide) {
            // Self-clean any orphaned/duplicate shotgun (e.g., from chunk reload or previous match)
            if (tablePos.equals(BlockPos.ZERO)) {
                if (this.tickCount > 40) {
                    this.discard();
                }
                return;
            }
            if (this.level().isLoaded(tablePos)) {
                if (!(this.level().getBlockEntity(tablePos) instanceof RouletteTableBlockEntity table)
                        || !table.isOwnedShotgun(this.getUUID())) {
                    this.discard();
                    return;
                }
            }
        }

        float targetYaw = getTargetYaw();
        float currentYaw = this.getYRot();
        float diff = Mth.wrapDegrees(targetYaw - currentYaw);
        float nextYaw = currentYaw + diff * 0.34f;
        this.setYRot(nextYaw);
        this.yRotO = currentYaw;

        // Smoothly adjust sideways tabletop resting vs first-person shoulder/chin held posture
        if (!tablePos.equals(BlockPos.ZERO)) {
            int holder = getHolderSeat();
            int pose = getPoseState();
            double cx = tablePos.getX() + 0.5;
            double cz = tablePos.getZ() + 0.5;
            double targetX = cx;
            double targetY = tablePos.getY() + 0.985;
            double targetZ = cz;
            if (holder == 0) {
                if (pose == POSE_AIM_SELF) {
                    targetX = cx;
                    targetY = tablePos.getY() + 1.54;
                    targetZ = cz + 0.92;
                } else {
                    targetX = cx + 0.16;
                    targetY = tablePos.getY() + 1.56;
                    targetZ = cz + 1.52;
                }
            } else if (holder == 1) {
                if (pose == POSE_AIM_SELF) {
                    targetX = cx;
                    targetY = tablePos.getY() + 1.52;
                    targetZ = cz - 0.90;
                } else {
                    targetX = cx;
                    targetY = tablePos.getY() + 1.54;
                    targetZ = cz - 0.98;
                }
            }
            Vec3 cur = this.position();
            this.xo = cur.x;
            this.yo = cur.y;
            this.zo = cur.z;
            double nx = Mth.lerp(0.32, cur.x, targetX);
            double ny = Mth.lerp(0.32, cur.y, targetY);
            double nz = Mth.lerp(0.32, cur.z, targetZ);
            this.setPos(nx, ny, nz);
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<ShotgunEntity> poseController = new AnimationController<>(this, "pose", 4, state -> {
            return switch (getPoseState()) {
                case POSE_PICKUP -> state.setAndContinue(ANIM_PICKUP);
                case POSE_AIM_TARGET -> state.setAndContinue(ANIM_AIM_TARGET);
                case POSE_AIM_SELF -> state.setAndContinue(ANIM_AIM_SELF);
                case POSE_PUT_DOWN -> state.setAndContinue(ANIM_PUT_DOWN);
                default -> state.setAndContinue(ANIM_IDLE_TABLE);
            };
        });
        poseController.setSoundKeyframeHandler(event -> playKeyframeSound(event.getKeyframeData().getSound()));

        AnimationController<ShotgunEntity> actionController = new AnimationController<>(this, "action", 0, state -> {
            int seq = getActionSeq();
            int action = getActionState();
            if (seq != lastPlayedActionSeq && action != ACTION_NONE) {
                lastPlayedActionSeq = seq;
                state.getController().forceAnimationReset();
                return switch (action) {
                    case ACTION_FIRE_LIVE -> state.setAndContinue(ANIM_FIRE_LIVE);
                    case ACTION_FIRE_BLANK -> state.setAndContinue(ANIM_FIRE_BLANK);
                    case ACTION_PUMP_EJECT -> state.setAndContinue(ANIM_PUMP_EJECT);
                    case ACTION_RELOAD_ONE -> state.setAndContinue(ANIM_RELOAD_ONE);
                    default -> PlayState.STOP;
                };
            }
            AnimationController.State ctrlState = state.getController().getAnimationState();
            if ((ctrlState == AnimationController.State.RUNNING || ctrlState == AnimationController.State.TRANSITIONING)
                    && !state.getController().hasAnimationFinished()) {
                return PlayState.CONTINUE;
            }
            return PlayState.STOP;
        });
        actionController.setSoundKeyframeHandler(event -> playKeyframeSound(event.getKeyframeData().getSound()));
        actionController.setParticleKeyframeHandler(event -> spawnKeyframeParticles(event.getKeyframeData().getEffect()));

        controllers.add(poseController, actionController);
    }

    private void playKeyframeSound(String key) {
        if (!this.level().isClientSide || key == null) {
            return;
        }
        SoundEvent sound = ModSounds.byKeyframeName(key);
        if (sound != null) {
            this.level().playLocalSound(getX(), getY() + 0.2, getZ(), sound, SoundSource.PLAYERS, 1.0f, 1.0f, false);
        }
    }

    private void spawnKeyframeParticles(String effect) {
        if (!this.level().isClientSide || effect == null) {
            return;
        }
        float yawRad = (float) Math.toRadians(getYRot() + (getPoseState() == POSE_AIM_SELF ? 180.0f : 0.0f));
        // Forward direction in MC: (-sin(yaw), 0, cos(yaw))
        double fwdX = -Mth.sin(yawRad);
        double fwdZ = Mth.cos(yawRad);
        if ("muzzle_flash".equals(effect)) {
            // Pull back 6.82px (0.426 blocks) when sawed off
            double dist = isSawedOff() ? 0.42 : 0.85;
            double px = getX() + fwdX * dist;
            double py = getY() + 0.25;
            double pz = getZ() + fwdZ * dist;
            for (int i = 0; i < 14; i++) {
                double spreadX = (this.random.nextDouble() - 0.5) * 0.14;
                double spreadY = (this.random.nextDouble() - 0.5) * 0.12;
                double spreadZ = (this.random.nextDouble() - 0.5) * 0.14;
                this.level().addParticle(ParticleTypes.FLAME, px, py, pz, fwdX * 0.18 + spreadX, spreadY, fwdZ * 0.18 + spreadZ);
                this.level().addParticle(ParticleTypes.SMOKE, px, py, pz, fwdX * 0.10 + spreadX, 0.04 + spreadY, fwdZ * 0.10 + spreadZ);
            }
            this.level().addParticle(ParticleTypes.FLASH, px, py, pz, 0, 0, 0);
        } else if ("eject_shell".equals(effect)) {
            // Small smoke puff from right-hand ejection port
            double rightX = -fwdZ;
            double rightZ = fwdX;
            this.level().addParticle(ParticleTypes.SMOKE, getX() + rightX * 0.18, getY() + 0.24, getZ() + rightZ * 0.18,
                    rightX * 0.05, 0.06, rightZ * 0.05);
        }
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public Component getName() {
        return Component.literal(isSawedOff() ? "锯短的 12 号霰弹枪（双倍伤害）" : "12 号霰弹枪");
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
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("TableX")) {
            setTablePos(new BlockPos(tag.getInt("TableX"), tag.getInt("TableY"), tag.getInt("TableZ")));
        }
        setPoseState(tag.getInt("PoseState"));
        setSawedOff(tag.getBoolean("SawedOff"));
        setTargetYaw(tag.getFloat("TargetYaw"));
        setHolderSeat(tag.getInt("HolderSeat"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        BlockPos pos = getTablePos();
        tag.putInt("TableX", pos.getX());
        tag.putInt("TableY", pos.getY());
        tag.putInt("TableZ", pos.getZ());
        tag.putInt("PoseState", getPoseState());
        tag.putBoolean("SawedOff", isSawedOff());
        tag.putFloat("TargetYaw", getTargetYaw());
        tag.putInt("HolderSeat", getHolderSeat());
    }
}
