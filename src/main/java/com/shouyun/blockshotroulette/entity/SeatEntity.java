package com.shouyun.blockshotroulette.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import com.shouyun.blockshotroulette.block.RouletteTableBlockEntity;

/**
 * Invisible rideable seat entity anchoring a player at Seat 0 (South) or Seat 1 (North).
 */
public class SeatEntity extends Entity {
    private static final EntityDataAccessor<BlockPos> TABLE_POS =
            SynchedEntityData.defineId(SeatEntity.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<Integer> SEAT_INDEX =
            SynchedEntityData.defineId(SeatEntity.class, EntityDataSerializers.INT);

    public SeatEntity(EntityType<?> entityType, Level level) {
        super(entityType, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(TABLE_POS, BlockPos.ZERO);
        builder.define(SEAT_INDEX, 0);
    }

    public void configure(BlockPos tablePos, int seatIndex) {
        this.entityData.set(TABLE_POS, tablePos);
        this.entityData.set(SEAT_INDEX, seatIndex);
        this.setYRot(seatIndex == 0 ? 180.0f : 0.0f);
    }

    public BlockPos getTablePos() {
        return this.entityData.get(TABLE_POS);
    }

    public int getSeatIndex() {
        return this.entityData.get(SEAT_INDEX);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            BlockPos tablePos = getTablePos();
            if (tablePos.equals(BlockPos.ZERO)
                    || !(this.level().getBlockEntity(tablePos) instanceof RouletteTableBlockEntity table)) {
                this.discard();
                return;
            }
            if (this.getPassengers().isEmpty() && this.tickCount > 20) {
                table.onSeatVacated(getSeatIndex());
                this.discard();
            }
        }
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return this.getPassengers().isEmpty();
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        BlockPos tablePos = getTablePos();
        if (!tablePos.equals(BlockPos.ZERO)) {
            double zOff = getSeatIndex() == 0 ? 2.5 : -2.5;
            return new Vec3(tablePos.getX() + 0.5, tablePos.getY() + 0.1, tablePos.getZ() + 0.5 + zOff);
        }
        return super.getDismountLocationForPassenger(passenger);
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (!this.level().isClientSide && passenger instanceof Player) {
            BlockPos tablePos = getTablePos();
            if (!tablePos.equals(BlockPos.ZERO)
                    && this.level().getBlockEntity(tablePos) instanceof RouletteTableBlockEntity table) {
                table.onSeatVacated(getSeatIndex());
            }
            this.discard();
        }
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
            this.entityData.set(TABLE_POS, new BlockPos(tag.getInt("TableX"), tag.getInt("TableY"), tag.getInt("TableZ")));
        }
        this.entityData.set(SEAT_INDEX, tag.getInt("SeatIndex"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        BlockPos pos = getTablePos();
        tag.putInt("TableX", pos.getX());
        tag.putInt("TableY", pos.getY());
        tag.putInt("TableZ", pos.getZ());
        tag.putInt("SeatIndex", getSeatIndex());
    }
}
