package com.shouyun.blockshotroulette.entity;

import net.minecraft.core.BlockPos;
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
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import com.shouyun.blockshotroulette.block.RouletteTableBlockEntity;
import com.shouyun.blockshotroulette.game.RouletteItemType;
import com.shouyun.blockshotroulette.registry.ModSounds;

/**
 * 3D tabletop prop entity representing one of the 8 roulette items sitting in a table slot.
 */
public class TablePropEntity extends Entity implements GeoEntity {
    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation ANIM_HOVER = RawAnimation.begin().thenLoop("hover");
    private static final RawAnimation ANIM_USE = RawAnimation.begin().thenPlayAndHold("use");

    private static final EntityDataAccessor<BlockPos> TABLE_POS =
            SynchedEntityData.defineId(TablePropEntity.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<Integer> ITEM_TYPE =
            SynchedEntityData.defineId(TablePropEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OWNER_SEAT =
            SynchedEntityData.defineId(TablePropEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SLOT_INDEX =
            SynchedEntityData.defineId(TablePropEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> USING =
            SynchedEntityData.defineId(TablePropEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> USE_DURATION =
            SynchedEntityData.defineId(TablePropEntity.class, EntityDataSerializers.INT);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private boolean clientHovered = false;
    private int despawnAfterTicks = -1;
    private int useTicks = 0;
    private boolean startCaptured = false;
    private double startX;
    private double startY;
    private double startZ;

    public TablePropEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(TABLE_POS, BlockPos.ZERO);
        builder.define(ITEM_TYPE, 0);
        builder.define(OWNER_SEAT, 0);
        builder.define(SLOT_INDEX, 0);
        builder.define(USING, false);
        builder.define(USE_DURATION, 36);
    }

    public void configure(BlockPos tablePos, RouletteItemType type, int ownerSeat, int slotIndex) {
        this.entityData.set(TABLE_POS, tablePos);
        this.entityData.set(ITEM_TYPE, type.ordinal());
        this.entityData.set(OWNER_SEAT, ownerSeat);
        this.entityData.set(SLOT_INDEX, slotIndex);
        this.entityData.set(USING, false);
        this.entityData.set(USE_DURATION, type.getUseDurationTicks());
        this.setYRot(ownerSeat == 0 ? 180.0f : 0.0f);
        this.yRotO = this.getYRot();
    }

    public BlockPos getTablePos() {
        return this.entityData.get(TABLE_POS);
    }

    public RouletteItemType getItemType() {
        return RouletteItemType.byOrdinal(this.entityData.get(ITEM_TYPE));
    }

    public int getOwnerSeat() {
        return this.entityData.get(OWNER_SEAT);
    }

    public int getSlotIndex() {
        return this.entityData.get(SLOT_INDEX);
    }

    public boolean isUsing() {
        return this.entityData.get(USING);
    }

    public void triggerUseAnimation(int durationTicks) {
        int dur = Math.max(durationTicks, 18);
        this.entityData.set(USE_DURATION, dur);
        this.entityData.set(USING, true);
        this.despawnAfterTicks = this.tickCount + dur;
    }

    public int getUseTicks() {
        return this.useTicks;
    }

    public int getUseDuration() {
        return Math.max(18, this.entityData.get(USE_DURATION));
    }

    public void setClientHovered(boolean hovered) {
        this.clientHovered = hovered;
    }

    public boolean isClientHovered() {
        return this.clientHovered;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        // Drive smooth Buckshot Roulette 3D item flight locally on both client and server during use
        if (isUsing()) {
            return;
        }
        super.lerpTo(x, y, z, yRot, xRot, steps);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && !isUsing()) {
            BlockPos tp = getTablePos();
            if (!tp.equals(BlockPos.ZERO) && this.level().isLoaded(tp)) {
                if (!(this.level().getBlockEntity(tp) instanceof RouletteTableBlockEntity table)
                        || !table.isOwnedProp(this.getUUID())) {
                    this.discard();
                    return;
                }
            }
        }
        if (isUsing()) {
            if (!startCaptured) {
                startX = getX();
                startY = getY();
                startZ = getZ();
                startCaptured = true;
            }
            useTicks++;
            applyBuckshotUseChoreography();
        } else {
            useTicks = 0;
            startCaptured = false;
        }
        if (!this.level().isClientSide && despawnAfterTicks > 0 && this.tickCount >= despawnAfterTicks) {
            this.discard();
        }
    }

    private void applyBuckshotUseChoreography() {
        BlockPos tp = getTablePos();
        if (tp.equals(BlockPos.ZERO)) {
            return;
        }
        double cx = tp.getX() + 0.5;
        double ty = tp.getY();
        double cz = tp.getZ() + 0.5;
        double seatSign = getOwnerSeat() == 0 ? 1.0 : -1.0;
        float baseYaw = getOwnerSeat() == 0 ? 180.0f : 0.0f;

        RouletteItemType type = getItemType();
        int t = this.useTicks;
        double tIn = smoothstep(t / 8.0);
        double arc = Math.sin(tIn * Math.PI) * 0.28;

        double targetX = startX;
        double targetY = startY;
        double targetZ = startZ;
        float targetYaw = baseYaw;

        switch (type) {
            case HANDSAW -> {
                // Fly directly onto the 12-gauge barrel, then saw back-and-forth aggressively with sparks!
                double heroX = cx + 0.14;
                double heroY = ty + 1.14;
                double heroZ = cz + 0.03 * seatSign;
                targetX = Mth.lerp(tIn, startX, heroX);
                targetY = Mth.lerp(tIn, startY, heroY) + arc;
                targetZ = Mth.lerp(tIn, startZ, heroZ);
                targetYaw = Mth.lerp((float) tIn, baseYaw, baseYaw + 90.0f);
                if (t > 8 && t <= 30) {
                    double sawPhase = (t - 8) * 1.45;
                    targetX += Math.sin(sawPhase) * 0.20;
                    targetY += Math.abs(Math.cos(sawPhase)) * 0.04;
                    targetZ += Math.cos(sawPhase) * 0.03;
                } else if (t > 30) {
                    double drop = smoothstep((t - 30) / 10.0);
                    targetY += drop * 0.16;
                    targetX += drop * 0.25 * seatSign;
                }
            }
            case SPYGLASS -> {
                // Sweep directly over the shotgun receiver breech to peer inside the chamber
                double heroX = cx;
                double heroY = ty + 1.46;
                double heroZ = cz + 0.34 * seatSign;
                targetX = Mth.lerp(tIn, startX, heroX);
                targetY = Mth.lerp(tIn, startY, heroY) + arc;
                targetZ = Mth.lerp(tIn, startZ, heroZ);
                if (t > 10 && t <= 26) {
                    targetY -= Math.sin(smoothstep((t - 10) / 8.0) * Math.PI * 0.5) * 0.09;
                }
            }
            case MILK_BUCKET -> {
                // Beat 1: Hoist straight up to user POV for rhythmic gulps; Beat 2: sweep aside to reveal shell eject
                double chugX = cx;
                double chugY = ty + 1.88;
                double chugZ = cz + 1.24 * seatSign;
                if (t <= 18) {
                    targetX = Mth.lerp(tIn, startX, chugX);
                    targetY = Mth.lerp(tIn, startY, chugY) + arc * 0.6;
                    targetZ = Mth.lerp(tIn, startZ, chugZ);
                    if (t > 7) {
                        targetY += Math.sin((t - 7) * 1.15) * 0.06;
                    }
                    targetYaw = baseYaw + (float) Math.sin(t * 0.5) * 8.0f;
                } else {
                    double aside = smoothstep((t - 18) / 8.0);
                    targetX = Mth.lerp(aside, chugX, cx - 0.58 * seatSign);
                    targetY = Mth.lerp(aside, chugY, ty + 1.26);
                    targetZ = Mth.lerp(aside, chugZ, cz + 0.52 * seatSign);
                    targetYaw = baseYaw + (float) (aside * 35.0 * seatSign);
                }
            }
            case CHAINS -> {
                // Beat 1: Hoist overhead at center; Beat 2: hurl violently across the table onto opponent's edge!
                double liftX = cx;
                double liftY = ty + 1.56;
                double liftZ = cz + 0.16 * seatSign;
                double oppZ = cz - 1.08 * seatSign;
                if (t <= 11) {
                    double u = smoothstep(t / 11.0);
                    targetX = Mth.lerp(u, startX, liftX);
                    targetY = Mth.lerp(u, startY, liftY) + Math.sin(u * Math.PI) * 0.18;
                    targetZ = Mth.lerp(u, startZ, liftZ);
                    targetYaw = baseYaw + (float) (u * 35.0);
                } else if (t <= 18) {
                    double slam = smoothstep((t - 11) / 7.0);
                    targetX = liftX;
                    targetY = Mth.lerp(slam, liftY, ty + 1.24) + Math.sin(slam * Math.PI) * 0.22;
                    targetZ = Mth.lerp(slam, liftZ, oppZ);
                    targetYaw = baseYaw + 35.0f + (float) (slam * 145.0);
                } else {
                    double rattle = Math.max(0.0, 1.0 - (t - 18) / 10.0);
                    targetX = liftX + Math.sin(t * 2.2) * 0.04 * rattle;
                    targetY = ty + 1.24 + Math.cos(t * 2.6) * 0.03 * rattle;
                    targetZ = oppZ;
                    targetYaw = baseYaw + 180.0f;
                }
            }
            case GOLDEN_APPLE -> {
                // Sweep right up to foreground POV with crisp bite-crunch pulses
                double heroX = cx;
                double heroY = ty + 1.90;
                double heroZ = cz + 1.32 * seatSign;
                targetX = Mth.lerp(tIn, startX, heroX);
                targetY = Mth.lerp(tIn, startY, heroY) + arc * 0.55;
                targetZ = Mth.lerp(tIn, startZ, heroZ);
                if (t > 7 && t <= 22) {
                    targetY += Math.sin((t - 7) * 1.65) * 0.05;
                }
                targetYaw = baseYaw + t * 7.5f;
            }
            case INVERTER -> {
                // Lift cleanly into foreground close-up, then jolt on polarity discharge at tick 16!
                double heroX = cx;
                double heroY = ty + 1.66;
                double heroZ = cz + 1.12 * seatSign;
                targetX = Mth.lerp(tIn, startX, heroX);
                targetY = Mth.lerp(tIn, startY, heroY) + arc * 0.5;
                targetZ = Mth.lerp(tIn, startZ, heroZ);
                if (t >= 15 && t <= 24) {
                    double jolt = Math.exp(-(t - 15) * 0.35);
                    targetY += jolt * 0.08;
                    targetZ -= jolt * 0.10 * seatSign;
                    targetX += Math.sin(t * 3.1) * 0.03 * jolt;
                }
                targetYaw = baseYaw + (t >= 16 ? 180.0f : (float) (tIn * 18.0));
            }
            case ENDER_PEARL -> {
                // Levitate to center-air vortex spinning rapidly before collapsing into a teleport steal!
                double heroX = cx;
                double heroY = ty + 1.64;
                double heroZ = cz;
                double swirlR = t < 20 ? 0.16 * smoothstep(t / 10.0) : Math.max(0.0, 0.16 * (1.0 - (t - 20) / 8.0));
                double angle = t * 0.55;
                targetX = Mth.lerp(tIn, startX, heroX) + Math.cos(angle) * swirlR;
                targetY = Mth.lerp(tIn, startY, heroY) + arc * 0.4 + Math.sin(t * 0.45) * 0.06;
                targetZ = Mth.lerp(tIn, startZ, heroZ) + Math.sin(angle) * swirlR;
                targetYaw = baseYaw + t * 26.0f;
            }
            case MINI_TOTEM -> {
                // Ascend into dramatic mid-air idol pose with radiant surge at tick 18
                double heroX = cx;
                double heroY = ty + 1.76;
                double heroZ = cz + 0.94 * seatSign;
                targetX = Mth.lerp(tIn, startX, heroX);
                targetY = Mth.lerp(tIn, startY, heroY) + arc * 0.45;
                targetZ = Mth.lerp(tIn, startZ, heroZ);
                if (t >= 18) {
                    targetY += Math.sin(Math.min(1.0, (t - 18) / 10.0) * Math.PI) * 0.16;
                }
                targetYaw = baseYaw + t * 16.0f;
            }
        }

        this.xo = getX();
        this.yo = getY();
        this.zo = getZ();
        this.yRotO = getYRot();
        this.setPos(targetX, targetY, targetZ);
        this.setYRot(targetYaw);
    }

    private static double smoothstep(double x) {
        double c = Mth.clamp(x, 0.0, 1.0);
        return c * c * (3.0 - 2.0 * c);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        AnimationController<TablePropEntity> controller = new AnimationController<>(this, "main", 2, state -> {
            if (isUsing()) {
                return state.setAndContinue(ANIM_USE);
            }
            if (clientHovered) {
                return state.setAndContinue(ANIM_HOVER);
            }
            return state.setAndContinue(ANIM_IDLE);
        });
        controller.setSoundKeyframeHandler(event -> {
            if (!this.level().isClientSide) {
                return;
            }
            SoundEvent sound = ModSounds.byKeyframeName(event.getKeyframeData().getSound());
            if (sound != null) {
                this.level().playLocalSound(getX(), getY() + 0.2, getZ(), sound, SoundSource.PLAYERS, 0.9f, 1.0f, false);
            }
        });
        controllers.add(controller);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public Component getName() {
        return getItemType().displayName();
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return !isUsing();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("TableX")) {
            this.entityData.set(TABLE_POS, new BlockPos(tag.getInt("TableX"), tag.getInt("TableY"), tag.getInt("TableZ")));
        }
        this.entityData.set(ITEM_TYPE, tag.getInt("ItemType"));
        this.entityData.set(OWNER_SEAT, tag.getInt("OwnerSeat"));
        this.entityData.set(SLOT_INDEX, tag.getInt("SlotIndex"));
        this.entityData.set(USING, tag.getBoolean("Using"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        BlockPos pos = getTablePos();
        tag.putInt("TableX", pos.getX());
        tag.putInt("TableY", pos.getY());
        tag.putInt("TableZ", pos.getZ());
        tag.putInt("ItemType", this.entityData.get(ITEM_TYPE));
        tag.putInt("OwnerSeat", getOwnerSeat());
        tag.putInt("SlotIndex", getSlotIndex());
        tag.putBoolean("Using", isUsing());
    }
}
