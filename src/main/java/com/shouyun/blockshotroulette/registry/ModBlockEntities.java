package com.shouyun.blockshotroulette.registry;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.shouyun.blockshotroulette.BlockshotRoulette;
import com.shouyun.blockshotroulette.block.DevilDoorBlockEntity;
import com.shouyun.blockshotroulette.block.RouletteTableBlockEntity;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, BlockshotRoulette.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DevilDoorBlockEntity>> DEVIL_DOOR =
            BLOCK_ENTITIES.register("devil_door",
                    () -> BlockEntityType.Builder.of(DevilDoorBlockEntity::new, ModBlocks.DEVIL_DOOR.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RouletteTableBlockEntity>> ROULETTE_TABLE =
            BLOCK_ENTITIES.register("roulette_table",
                    () -> BlockEntityType.Builder.of(RouletteTableBlockEntity::new, ModBlocks.ROULETTE_TABLE.get()).build(null));

    private ModBlockEntities() {}
}
