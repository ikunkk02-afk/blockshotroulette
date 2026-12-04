package com.shouyun.blockshotroulette.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * 3D shotgun shell entity shown on the loading tray or ejected during pump_eject.
 */
public class ShotgunShellEntity extends Entity implements GeoEntity {
    public static final int KIND_UNKNOWN = 0;
    public static final int KIND_LIVE = 1;
    public static final int KIND_BLANK = 2;

    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation ANIM_EJECT_SPIN = RawAnimation.begin().thenPlayAndHold("eject_spin");

    private static final EntityDataAccessor<Integer> SHELL_KIND =
            SynchedEntityData.defineId(ShotgunShellEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> EJECTED =
            SynchedEntityData.defineId(ShotgunShellEntity.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int maxLifeTicks = -1;

    public ShotgunShellEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SHELL_KIND, KIND_UNKNOWN);
        builder.define(EJECTED, false);
    }

    public void configure(int kind, boolean ejected, int lifeTicks) {
        this.entityData.set(SHELL_KIND, kind);
        this.entityData.set(EJECTED, ejected);
        this.maxLifeTicks = lifeTicks;
    }

    public int getShellKind() {
        return this.entityData.get(SHELL_KIND);
    }

    public boolean isEjected() {
        return this.entityData.get(EJECTED);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && maxLifeTicks > 0 && this.tickCount >= maxLifeTicks) {
            this.discard();
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 0, state ->
                state.setAndContinue(isEjected() ? ANIM_EJECT_SPIN : ANIM_IDLE)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public Component getName() {
        return switch (getShellKind()) {
            case KIND_LIVE -> Component.literal("实弹（红）");
            case KIND_BLANK -> Component.literal("空包弹（蓝）");
            default -> Component.literal("12 号霰弹");
        };
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.entityData.set(SHELL_KIND, tag.getInt("ShellKind"));
        this.entityData.set(EJECTED, tag.getBoolean("Ejected"));
        this.maxLifeTicks = tag.getInt("MaxLife");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("ShellKind", getShellKind());
        tag.putBoolean("Ejected", isEjected());
        tag.putInt("MaxLife", this.maxLifeTicks);
    }
}
