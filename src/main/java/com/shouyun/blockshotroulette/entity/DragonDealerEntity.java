package com.shouyun.blockshotroulette.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import com.shouyun.blockshotroulette.block.RouletteTableBlockEntity;

/**
 * Tabletop miniature Ender Dragon Boss avatar rendered using the authentic vanilla EnderDragonRenderer
 * scaled down to loom menacingly across the North side of the Roulette Table without destroying blocks
 * or interfering with The End's EndDragonFight.
 */
public class DragonDealerEntity extends Entity {
    private static final EntityDataAccessor<BlockPos> TABLE_POS =
            SynchedEntityData.defineId(DragonDealerEntity.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<Float> HEAD_YAW =
            SynchedEntityData.defineId(DragonDealerEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> HEAD_PITCH =
            SynchedEntityData.defineId(DragonDealerEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> HURT_FLASH =
            SynchedEntityData.defineId(DragonDealerEntity.class, EntityDataSerializers.INT);

    public DragonDealerEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(TABLE_POS, BlockPos.ZERO);
        builder.define(HEAD_YAW, 0.0f);
        builder.define(HEAD_PITCH, 0.0f);
        builder.define(HURT_FLASH, 0);
    }

    public void setTablePos(BlockPos pos) {
        this.entityData.set(TABLE_POS, pos);
    }

    public BlockPos getTablePos() {
        return this.entityData.get(TABLE_POS);
    }

    public void setHeadAngles(float yaw, float pitch) {
        this.entityData.set(HEAD_YAW, yaw);
        this.entityData.set(HEAD_PITCH, pitch);
    }

    public float getHeadYaw() {
        return this.entityData.get(HEAD_YAW);
    }

    public float getHeadPitch() {
        return this.entityData.get(HEAD_PITCH);
    }

    public void triggerHurtFlash(int ticks) {
        this.entityData.set(HURT_FLASH, Math.max(0, ticks));
    }

    public int getHurtFlash() {
        return this.entityData.get(HURT_FLASH);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            BlockPos tp = getTablePos();
            if (tp.equals(BlockPos.ZERO)) {
                if (this.tickCount > 40) {
                    this.discard();
                }
                return;
            }
            if (this.level().isLoaded(tp)) {
                if (!(this.level().getBlockEntity(tp) instanceof RouletteTableBlockEntity table)
                        || !table.isOwnedDealer(this.getUUID())) {
                    this.discard();
                    return;
                }
            }
            int hurt = getHurtFlash();
            if (hurt > 0) {
                this.entityData.set(HURT_FLASH, hurt - 1);
            }
        }
    }

    @Override
    public Component getName() {
        return Component.literal("末影龙");
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        // Keep wings & tail visible cleanly without frustum culling pop-out
        return super.getBoundingBoxForCulling().inflate(4.0);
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
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("TableX")) {
            setTablePos(new BlockPos(tag.getInt("TableX"), tag.getInt("TableY"), tag.getInt("TableZ")));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        BlockPos pos = getTablePos();
        tag.putInt("TableX", pos.getX());
        tag.putInt("TableY", pos.getY());
        tag.putInt("TableZ", pos.getZ());
    }
}
